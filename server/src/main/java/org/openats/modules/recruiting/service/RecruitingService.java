package org.openats.modules.recruiting.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.organization.api.EmployeeProfile;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.openats.modules.recruiting.constant.RecruitingCatalog;
import org.openats.modules.recruiting.api.ConfigurationAccess;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties.Approval;
import org.openats.modules.recruiting.dto.*;
import org.openats.modules.recruiting.entity.*;
import org.openats.modules.recruiting.mapper.RecruitingMapper;
import org.openats.modules.recruiting.vo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RecruitingService implements OpeningAccess, ConfigurationAccess {
    private final CurrentStaff identity;
    private final EmployeeDirectory directory;
    private final RecruitingMapper mapper;
    private final org.openats.modules.permission.api.EmployeeAccess employeeAccess;

    @Override
    public List<Reviewer> reviewers(Long company, Long department) {
        var approved = policyFor(mapper.company(company,false));
        if (approved==null || !approved.getDepartmentIds().contains(department)) return List.of();
        var rows = mapper.eligibleRows(company,department).stream()
                .filter(a -> "R11".equals(a.getRoleCode())).toList();
        if (rows.isEmpty()) return List.of();
        var profiles = directory.membershipProfiles(rows.stream().map(AssignmentEntity::getEmployeeId).distinct().toList());
        return rows.stream().filter(a -> {
            var employee = profiles.get(a.getEmployeeId());
            return "ACTIVE".equals(status(a,employee,approved)) && employeeAccess.permitted(employee).test("offer:review");
        }).map(a -> new Reviewer(a.getAssignmentId(),a.getEmployeeId(),profiles.get(a.getEmployeeId()).getActualName())).toList();
    }
    private final RecruitingApprovalProperties policy;

    @Transactional(readOnly = true, isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public ApiResponse<RecruitingChoicesVO> choices(String purpose, Long company, Long department, String ref) {
        Long actor = identity.currentStaffId();
        if (actor == null || !active(directory.membershipProfiles(List.of(actor)).get(actor))) return denied();
        if ("initialize".equals(purpose)) {
            if (!administrator() || ref.isBlank()) return denied();
            Approval a = approval(ref);
            if (a == null || a.getAdminEmployeeId() == null || !a.getMemberEmployeeIds().contains(a.getAdminEmployeeId())
                    || actor.equals(a.getAdminEmployeeId())) return denied();
            return people(a, List.of(a.getAdminEmployeeId()), "initialize");
        }
        if (company == null) return denied();
        Approval a = policyFor(mapper.company(company, false));
        if (a == null) return denied();
        if (purpose == null) return denied();
        if (RecruitingCatalog.ACTIONS.containsKey(purpose)) {
            if (!identity.has("recruiting:assignment:grant") || !manager(company, actor, a)) return denied();
            var permitted = switch (purpose) {
                case "R03" -> a.getManagerEmployeeIds();
                case "R11" -> a.getApproverEmployeeIds();
                case "R09" -> a.getInterviewerEmployeeIds();
                default -> a.getMemberEmployeeIds();
            };
            return people(a, mapper.members(company).stream().filter(id -> !actor.equals(id)
                    && permitted.contains(id) && a.getMemberEmployeeIds().contains(id)).toList(), purpose);
        }
        if (department == null || !a.getDepartmentIds().contains(department)) return denied();
        String action = switch (purpose) {
            case "create" -> "OPENING_CREATE";
            case "transfer" -> "OPENING_REASSIGN";
            case "talent" -> "APPLICATION_REGISTER";
            case "screen" -> "APPLICATION_ADVANCE";
            case "schedule" -> "INTERVIEW_SCHEDULE";
            case "release" -> "OFFER_REASSIGN";
            default -> null;
        };
        if (action == null || !identity.has(action.toLowerCase(Locale.ROOT).replace('_', ':'))
                || grants(company, actor).stream().noneMatch(g -> g.permits(department, action))) return denied();
        var rows = mapper.eligibleRows(company, department);
        var profiles = directory.membershipProfiles(rows.stream().map(AssignmentEntity::getEmployeeId).distinct().toList());
        var ids = rows.stream().filter(row -> "ACTIVE".equals(status(row, profiles.get(row.getEmployeeId()), a)))
                .filter(row -> {
                    var actions = values(row.getActions());
                    if ("talent".equals(purpose)) return !actor.equals(row.getEmployeeId()) &&
                            "R04".equals(row.getRoleCode()) && actions.containsAll(List.of("APPLICATION_READ","RESUME_READ"))
                            && values(row.getFields()).contains("CONTACT");
                    if ("screen".equals(purpose)) return !actor.equals(row.getEmployeeId()) &&
                            (actions.contains("SCREEN_EVALUATE") || "R03".equals(row.getRoleCode()) || "R04".equals(row.getRoleCode()) && actions.contains("APPLICATION_READ"));
                    if ("schedule".equals(purpose)) return "R09".equals(row.getRoleCode()) && actions.contains("INTERVIEW_RESULT");
                    if (!"R04".equals(row.getRoleCode())) return false;
                    return "release".equals(purpose) ? actions.containsAll(List.of("OFFER_READ", "OFFER_RELEASE"))
                            : actions.contains("OPENING_READ");
                }).map(AssignmentEntity::getEmployeeId).distinct().toList();
        return people(a, ids, purpose);
    }

    private ApiResponse<RecruitingChoicesVO> people(Approval a, List<Long> ids, String purpose) {
        boolean initial = "initialize".equals(purpose);
        var names = directory.departmentNames(a.getDepartmentIds());
        var profiles = directory.membershipProfiles(ids);
        var people = ids.stream().map(profiles::get).filter(RecruitingService::active)
                .filter(p -> names.containsKey(p.getDepartmentId()))
                .map(p -> new RecruitingChoicesVO.Person(p.getEmployeeId(), p.getActualName(), names.get(p.getDepartmentId())))
                .sorted(Comparator.comparing(RecruitingChoicesVO.Person::id)).toList();
        return ApiResponse.ok(new RecruitingChoicesVO(people, initial ? names : Map.of(), initial ? a.getCompanyName() : null,
                RecruitingRolePolicy.actions(purpose, a), RecruitingRolePolicy.fields(purpose, a)));
    }

    @Transactional
    public ApiResponse<RecruitingReceiptVO> initialize(RecruitingInitializeDTO input) {
        Long actor = identity.currentStaffId();
        if (actor == null || !administrator() || actor.equals(input.getAdminEmployeeId())) return denied();
        Approval approved = approval(input.getApprovalRef());
        if (approved == null || !input.getCompanyName().equals(approved.getCompanyName())
                || !input.getAdminEmployeeId().equals(approved.getAdminEmployeeId())
                || !sameIds(input.getDepartmentIds(), approved.getDepartmentIds())) return denied();

        var members = approved.getMemberEmployeeIds();
        var departments = approved.getDepartmentIds();
        if (!members.contains(approved.getAdminEmployeeId()) || !sameIds(members, members)
                || !directory.lockActiveEmployeeIds(members).containsAll(members)
                || directory.departmentNames(departments).size() != departments.size()) return denied();
        var profiles = directory.membershipProfiles(members);
        for (var id : members) {
            var profile = profiles.get(id);
            if (!active(profile) || !departments.contains(profile.getDepartmentId())) return denied();
        }

        var company = new CompanyEntity();
        company.setCompanyName(approved.getCompanyName());
        company.setApprovalRef(approved.getApprovalRef());
        // Unique approval_ref arbitrates simultaneous first writes before a company row exists.
        boolean created = mapper.createCompany(company, actor) == 1;
        if (!created) {
            company = mapper.companyByRef(approved.getApprovalRef());
        }
        Long id = company.getCompanyId();
        var key = command(id, actor, "INITIALIZE", input.getRequestId(), input.getApprovalRef(),
                input.getCompanyName(), input.getAdminEmployeeId(), sorted(departments), sorted(members));
        if (!created) {
            var prior = mapper.receipt(key);
            return prior == null ? conflict("该核准名单已初始化") : replay(key, prior);
        }
        for (Long department : departments) mapper.addDepartment(id, department);
        for (Long member : members) mapper.addMember(id, member, profiles.get(member).getDepartmentId());
        var row = new AssignmentEntity();
        row.setCompanyId(id);
        row.setEmployeeId(input.getAdminEmployeeId());
        row.setRoleCode("R02");
        row.setActions("MANAGE_ASSIGNMENTS");
        row.setFields("");
        mapper.addAssignment(row, actor);
        return remember(key, row.getAssignmentId(), 1L);
    }

    @Transactional(readOnly = true)
    public ApiResponse<RecruitingContextVO> context() {
        Long actor = identity.currentStaffId();
        if (actor == null) return denied();
        var me = directory.membershipProfiles(List.of(actor)).get(actor);
        if (!active(me)) return denied();
        var groups = mapper.mine(actor).stream().collect(Collectors.groupingBy(
                AssignmentEntity::getCompanyId, LinkedHashMap::new, Collectors.toList()));
        var companies = new ArrayList<RecruitingContextVO.Company>();
        for (var entry : groups.entrySet()) {
            var company = mapper.company(entry.getKey(), false);
            Approval approved = policyFor(company);
            var effective = entry.getValue().stream()
                    .filter(row -> "ACTIVE".equals(status(row, me, approved)))
                    .map(row -> view(row, me, "ACTIVE")).toList();
            if (effective.isEmpty()) continue;
            var ids = effective.stream().anyMatch(row -> row.departmentId() == null)
                    ? mapper.departments(entry.getKey())
                    : effective.stream().map(AssignmentVO::departmentId).distinct().sorted().toList();
            var config = effective.stream().anyMatch(row -> "R02".equals(row.roleCode()))
                    ? configurationActions(approved) : List.<String>of();
            companies.add(new RecruitingContextVO.Company(entry.getKey(), company.getCompanyName(), ids,
                    directory.departmentNames(ids), effective, config));
        }
        return ApiResponse.ok(new RecruitingContextVO(companies));
    }

    @Transactional(readOnly = true, isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public ApiResponse<PageResult<AssignmentVO>> assignments(RecruitingQueryDTO input) {
        Long actor = identity.currentStaffId();
        if (actor == null) return denied();
        Long company = input.getCompanyId();
        Approval approved = policyFor(mapper.company(company, false));
        if (!manager(company, actor, approved)) return denied();
        var department = input.getDepartmentId();
        if (department != null && !approved.getDepartmentIds().contains(department)) return denied();
        int size = input.getPageSize();
        long total = mapper.count(company, department);
        var rows = mapper.page(company, department, (input.getPageNum() - 1L) * size, size);
        var employees = directory.membershipProfiles(rows.stream().map(AssignmentEntity::getEmployeeId).distinct().toList());
        var page = new PageResult<AssignmentVO>();
        page.setPageNum(input.getPageNum().longValue());
        page.setPageSize((long) size);
        page.setTotal(total);
        page.setPages((total + size - 1) / size);
        page.setEmptyFlag(rows.isEmpty());
        page.setList(rows.stream().map(row -> {
            var employee = employees.get(row.getEmployeeId());
            return view(row, employee, status(row, employee, approved));
        }).toList());
        return ApiResponse.ok(page);
    }

    @Transactional
    public ApiResponse<RecruitingReceiptVO> grant(RecruitingGrantDTO input) {
        Long actor = identity.currentStaffId();
        Long target = input.getEmployeeId();
        if (actor == null || actor.equals(target) || ("R06".equals(input.getRoleCode()) && input.getDepartmentId()==null)) return denied();
        Long company = input.getCompanyId();
        // All changes to a company's grants acquire the same row before re-checking delegation.
        Approval approved = policyFor(mapper.company(company, true));
        if (approved == null || !input.getApprovalRef().equals(approved.getApprovalRef())
                || !approved.getMemberEmployeeIds().contains(target)
                || !directory.lockActiveEmployeeIds(List.of(actor, target)).containsAll(List.of(actor, target))
                || !manager(company, actor, approved)) return denied();

        var department = mapper.membership(company, target);
        var employee = directory.membershipProfiles(List.of(target)).get(target);
        if (department == null || !active(employee) || !department.equals(employee.getDepartmentId())
                || (input.getDepartmentId() != null && !department.equals(input.getDepartmentId()))
                || !RecruitingRolePolicy.allowed(input.getRoleCode(), target,
                    input.getActions(), input.getFields(), approved)) return denied();

        String actions = String.join(",", sorted(input.getActions()));
        String fields = String.join(",", sorted(input.getFields()));
        // Preserve digests of T02 grants on upgrade.
        Object subject = "R04".equals(input.getRoleCode()) ? target : input.getRoleCode() + "/" + target;
        var key = command(company, actor, "GRANT", input.getRequestId(), subject, input.getDepartmentId(),
                actions, fields, input.getValidUntil(), input.getApprovalRef());
        var prior = mapper.receipt(key);
        if (prior != null) return replay(key, prior);
        if (input.getValidUntil() != null && !input.getValidUntil().isAfter(Instant.now())) {
            return conflict("授权截止时间必须晚于当前时间");
        }
        var row = new AssignmentEntity();
        row.setCompanyId(company);
        row.setEmployeeId(target);
        row.setDepartmentId(input.getDepartmentId());
        row.setRoleCode(input.getRoleCode());
        row.setActions(actions);
        row.setFields(fields);
        if (input.getValidUntil() != null) row.setValidUntil(input.getValidUntil().atOffset(ZoneOffset.UTC));
        mapper.addAssignment(row, actor);
        return remember(key, row.getAssignmentId(), 1L);
    }

    @Transactional
    public ApiResponse<RecruitingReceiptVO> revoke(RecruitingRevokeDTO input) {
        Long actor = identity.currentStaffId();
        if (actor == null) return denied();
        Long company = input.getCompanyId();
        var subject = mapper.company(company, true);
        if (subject == null || !directory.lockActiveEmployeeIds(List.of(actor)).contains(actor)) return denied();
        var row = mapper.assignment(company, input.getAssignmentId());
        if (row == null || actor.equals(row.getEmployeeId())) return denied();
        if ("R02".equals(row.getRoleCode())) {
            if (!administrator()) return denied();
        } else if (!manager(company, actor, policyFor(subject))) {
            return denied();
        }
        var key = command(company, actor, "REVOKE", input.getRequestId(),
                input.getAssignmentId(), input.getExpectedVersion(), input.getReason());
        var prior = mapper.receipt(key);
        if (prior != null) return replay(key, prior);
        if (mapper.revoke(company, input.getAssignmentId(), input.getExpectedVersion(), actor, input.getReason()) != 1) {
            return conflict("分工已发生变化，请刷新后重试");
        }
        return remember(key, input.getAssignmentId(), input.getExpectedVersion() + 1);
    }

    private boolean administrator() {
        var staff = identity.currentStaff();
        return staff != null && Boolean.TRUE.equals(staff.getAdministratorFlag());
    }

    private Approval approval(String ref) {
        var matches = policy.getApprovals().stream().filter(a -> ref.equals(a.getApprovalRef())).toList();
        return matches.size() == 1 ? matches.get(0) : null;
    }

    private Approval policyFor(CompanyEntity company) {
        if (company == null) return null;
        var a = approval(company.getApprovalRef());
        return a != null && company.getCompanyName().equals(a.getCompanyName())
                && sameIds(mapper.departments(company.getCompanyId()), a.getDepartmentIds()) ? a : null;
    }

    private static boolean sameIds(List<Long> a, List<Long> b) {
        return !a.isEmpty() && a.size() == b.size() && a.stream().allMatch(id -> id != null && id > 0)
                && new HashSet<>(a).size() == a.size() && new HashSet<>(a).equals(new HashSet<>(b));
    }

    private static <T extends Comparable<? super T>> List<T> sorted(List<T> items) {
        return items.stream().sorted().toList();
    }

    private static boolean active(EmployeeProfile p) {
        return p != null && Boolean.FALSE.equals(p.getDisabledFlag()) && Boolean.FALSE.equals(p.getDeletedFlag());
    }

    private boolean manager(Long company, Long actor, Approval approved) {
        if (approved == null) return false;
        var row = mapper.manager(company, actor);
        return row != null && "ACTIVE".equals(status(row, directory.membershipProfiles(List.of(actor)).get(actor), approved));
    }

    private static String status(AssignmentEntity row, EmployeeProfile employee, Approval approved) {
        if (row.getRevokedAt() != null) return "REVOKED";
        if (row.getValidUntil() != null && !row.getValidUntil().toInstant().isAfter(Instant.now())) return "EXPIRED";
        if (approved == null || !active(employee) || !row.getMemberDepartment().equals(employee.getDepartmentId())
                || !approved.getDepartmentIds().contains(row.getMemberDepartment())
                || !approved.getMemberEmployeeIds().contains(row.getEmployeeId())) return "INACTIVE";
        if ("R06".equals(row.getRoleCode()) && row.getDepartmentId()==null) return "INACTIVE";
        boolean valid = switch (row.getRoleCode()) {
            case "R02" -> row.getEmployeeId().equals(approved.getAdminEmployeeId())
                    && row.getDepartmentId() == null && "MANAGE_ASSIGNMENTS".equals(row.getActions())
                    && row.getFields().isEmpty();
            case "R03", "R04", "R06", "R07", "R08", "R09", "R11" -> RecruitingRolePolicy.allowed(row.getRoleCode(), row.getEmployeeId(),
                    values(row.getActions()), values(row.getFields()), approved);
            default -> false;
        };
        return valid ? "ACTIVE" : "INACTIVE";
    }

    private List<String> configurationActions(Approval approved) {
        var configured = approved.getConfigActions();
        if (configured == null || configured.isEmpty() || new HashSet<>(configured).size() != configured.size()
                || configured.stream().anyMatch(a -> a == null || !RecruitingRolePolicy.CONFIG_PERMISSIONS.containsKey(a))) {
            return List.of();
        }
        return configured.stream().filter(a -> identity.has(RecruitingRolePolicy.CONFIG_PERMISSIONS.get(a)))
                .sorted().toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Long configurationGrant(Long company, String action) {
        return checkConfiguration(company, action, false);
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public Long lockConfigurationGrant(Long company, String action) {
        return checkConfiguration(company, action, true);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean configurationDepartment(Long company, String action, Long department) {
        return department != null && checkConfiguration(company, action, false) != null
                && mapper.departments(company).contains(department);
    }

    private Long checkConfiguration(Long company, String action, boolean lock) {
        Long actor = identity.currentStaffId();
        if (actor == null || company == null || action == null) return null;
        var approved = policyFor(mapper.company(company, lock));
        if (approved == null || !actor.equals(approved.getAdminEmployeeId())
                || (lock && !directory.lockActiveEmployeeIds(List.of(actor)).contains(actor))) return null;
        var row = mapper.manager(company, actor);
        if (row == null || !"ACTIVE".equals(status(row, directory.membershipProfiles(List.of(actor)).get(actor), approved))
                || !configurationActions(approved).contains(action)) return null;
        return row.getAssignmentId();
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public boolean lockIntakeOwner(Long company, Long department, Long owner) {
        var approved = policyFor(mapper.company(company, true));
        return approved != null && approved.getDepartmentIds().contains(department)
                && approved.getMemberEmployeeIds().contains(owner)
                && directory.lockActiveEmployeeIds(List.of(owner)).contains(owner)
                && directory.departmentNames(List.of(department)).containsKey(department);
    }

    @Override
    public java.util.Map<Long, Grant> activeAssignments(Long company, List<Long> ids) {
        if (ids.isEmpty()) return java.util.Map.of();
        Approval approved = policyFor(mapper.company(company, false));
        if (approved == null) return java.util.Map.of();
        var rows = mapper.assignments(company, ids);
        var profiles = directory.membershipProfiles(rows.stream().map(AssignmentEntity::getEmployeeId).distinct().toList());
        return rows.stream().filter(row -> !"R02".equals(row.getRoleCode())
                        && "ACTIVE".equals(status(row, profiles.get(row.getEmployeeId()), approved)))
                .collect(java.util.stream.Collectors.toMap(AssignmentEntity::getAssignmentId, row ->
                        new Grant(row.getAssignmentId(), row.getDepartmentId(), "R03".equals(row.getRoleCode()),
                                values(row.getActions()), values(row.getFields()))));
    }

    @Override
    public List<Grant> grants(Long company, Long employee) {
        Approval approved = policyFor(mapper.company(company, false));
        if (approved == null || !approved.getMemberEmployeeIds().contains(employee)) return List.of();
        var profile = directory.membershipProfiles(List.of(employee)).get(employee);
        return mapper.mine(employee).stream().filter(a -> company.equals(a.getCompanyId()))
                .filter(a -> !"R02".equals(a.getRoleCode()) && "ACTIVE".equals(status(a, profile, approved)))
                .map(a -> new Grant(a.getAssignmentId(), a.getDepartmentId(), "R03".equals(a.getRoleCode()),
                        values(a.getActions()), values(a.getFields())))
                .toList();
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public boolean lockForWrite(Long company, Long department, Long actor, Long owner) {
        return actor != null && actor.equals(identity.currentStaffId()) && department != null && owner != null
                && lockForWrite(company, List.of(department), List.of(owner));
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public boolean lockForWrite(Long company, List<Long> departments, List<Long> owners) {
        Long actor = identity.currentStaffId();
        if (company == null || actor == null || departments == null || departments.isEmpty()
                || owners == null || owners.isEmpty() || departments.stream().anyMatch(Objects::isNull)
                || owners.stream().anyMatch(Objects::isNull)) return false;
        var approved = policyFor(mapper.company(company, true));
        var employees = new TreeSet<>(owners);
        employees.add(actor);
        var ids = List.copyOf(employees);
        var scope = departments.stream().distinct().sorted().toList();
        return approved != null && approved.getDepartmentIds().containsAll(scope)
                && approved.getMemberEmployeeIds().containsAll(ids)
                && directory.lockActiveEmployeeIds(ids).containsAll(ids)
                && directory.departmentNames(scope).keySet().containsAll(scope);
    }

    private static List<String> values(String csv) {
        return csv.isBlank() ? List.of() : List.of(csv.split(",", -1));
    }

    private static AssignmentVO view(AssignmentEntity row, EmployeeProfile employee, String status) {
        String name = active(employee) && row.getMemberDepartment().equals(employee.getDepartmentId())
                && !"INACTIVE".equals(status) ? employee.getActualName() : null;
        return new AssignmentVO(row.getCompanyId(), row.getAssignmentId(), row.getEmployeeId(), name,
                row.getRoleCode(), row.getDepartmentId(), values(row.getActions()), values(row.getFields()),
                row.getValidUntil() == null ? null : row.getValidUntil().toInstant(), status, row.getVersion());
    }

    private static ReceiptEntity command(Long company, Long actor, String command, String request, Object... parts) {
        var key = new ReceiptEntity();
        key.setCompanyId(company);
        key.setActorId(actor);
        key.setCommand(command);
        key.setRequestId(request);
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            for (Object part : parts) {
                String s = part == null ? "" : part.toString();
                digest.update(((part == null ? -1 : s.length()) + ":" + s).getBytes(StandardCharsets.UTF_8));
            }
            key.setContentDigest(HexFormat.of().formatHex(digest.digest()));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        return key;
    }

    private static ApiResponse<RecruitingReceiptVO> replay(ReceiptEntity key, ReceiptEntity prior) {
        if (!key.getContentDigest().equals(prior.getContentDigest())) return conflict("请求编号已用于其他内容");
        return ApiResponse.ok(new RecruitingReceiptVO(key.getCompanyId(), prior.getAssignmentId(), prior.getVersion()));
    }

    private ApiResponse<RecruitingReceiptVO> remember(ReceiptEntity key, Long id, Long version) {
        key.setAssignmentId(id);
        key.setVersion(version);
        mapper.remember(key);
        return replay(key, key);
    }

    private static <T> ApiResponse<T> denied() {
        return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
    }

    private static <T> ApiResponse<T> conflict(String message) {
        return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR, message);
    }
}
