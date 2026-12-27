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
public class RecruitingService implements OpeningAccess {
    private static final Set<String> ACTIONS = Set.of("OPENING_CREATE", "OPENING_READ", "APPLICATION_READ",
            "OPENING_REASSIGN", "APPLICATION_REGISTER", "RESUME_READ", "RESUME_REUSE", "APPLICATION_ADVANCE",
            "INTERVIEW_SCHEDULE", "INTERVIEW_ATTENDANCE", "INTERVIEW_RESULT",
            "OFFER_READ", "OFFER_CREATE", "SALARY_WRITE", "OFFER_ISSUE",
            "OFFER_RESPOND", "OFFER_RELEASE", "OFFER_ARRIVAL", "OFFER_REASSIGN");
    private static final Set<String> FIELDS = Set.of("CONTACT", "SALARY");
    private final CurrentStaff identity;
    private final EmployeeDirectory directory;
    private final RecruitingMapper mapper;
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
            return people(a, List.of(a.getAdminEmployeeId()), true);
        }
        if (company == null) return denied();
        Approval a = policyFor(mapper.company(company, false));
        if (a == null) return denied();
        if (Set.of("R03", "R04", "R09").contains(purpose)) {
            if (!identity.has("recruiting:assignment:grant") || !manager(company, actor, a)) return denied();
            var permitted = switch (purpose) {
                case "R03" -> a.getManagerEmployeeIds();
                case "R09" -> a.getInterviewerEmployeeIds();
                default -> a.getMemberEmployeeIds();
            };
            return people(a, mapper.members(company).stream().filter(id -> !actor.equals(id)
                    && permitted.contains(id) && a.getMemberEmployeeIds().contains(id)).toList(), false);
        }
        if (department == null || !a.getDepartmentIds().contains(department)) return denied();
        String action = switch (purpose) {
            case "create" -> "OPENING_CREATE";
            case "transfer" -> "OPENING_REASSIGN";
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
                    if ("schedule".equals(purpose)) return "R09".equals(row.getRoleCode()) && actions.contains("INTERVIEW_RESULT");
                    if (!"R04".equals(row.getRoleCode())) return false;
                    return "release".equals(purpose) ? actions.containsAll(List.of("OFFER_READ", "OFFER_RELEASE"))
                            : actions.contains("OPENING_READ");
                }).map(AssignmentEntity::getEmployeeId).distinct().toList();
        return people(a, ids, false);
    }

    private ApiResponse<RecruitingChoicesVO> people(Approval a, List<Long> ids, boolean initial) {
        var names = directory.departmentNames(a.getDepartmentIds());
        var profiles = directory.membershipProfiles(ids);
        var people = ids.stream().map(profiles::get).filter(RecruitingService::active)
                .filter(p -> names.containsKey(p.getDepartmentId()))
                .map(p -> new RecruitingChoicesVO.Person(p.getEmployeeId(), p.getActualName(), names.get(p.getDepartmentId())))
                .sorted(Comparator.comparing(RecruitingChoicesVO.Person::id)).toList();
        return ApiResponse.ok(new RecruitingChoicesVO(people, initial ? names : Map.of(), initial ? a.getCompanyName() : null));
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
            companies.add(new RecruitingContextVO.Company(entry.getKey(), company.getCompanyName(), ids, directory.departmentNames(ids), effective));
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
        if (actor == null || actor.equals(target)) return denied();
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
                || !allowed(input.getActions(), input.getFields(), approved)
                || ("R09".equals(input.getRoleCode()) && !input.getFields().isEmpty())
                || !eligibleRole(input.getRoleCode(), target, input.getActions(), approved)) return denied();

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
        boolean valid = switch (row.getRoleCode()) {
            case "R02" -> row.getEmployeeId().equals(approved.getAdminEmployeeId());
            case "R03", "R04", "R09" -> eligibleRole(row.getRoleCode(), row.getEmployeeId(), values(row.getActions()), approved)
                    && (!"R09".equals(row.getRoleCode()) || row.getFields().isEmpty())
                    && allowed(values(row.getActions()), values(row.getFields()), approved);
            default -> false;
        };
        return valid ? "ACTIVE" : "INACTIVE";
    }

    private static boolean eligibleRole(String role, Long target, List<String> actions, Approval approved) {
        if ("R09".equals(role)) return approved.getInterviewerEmployeeIds().contains(target)
                && actions.contains("INTERVIEW_RESULT")
                && Set.of("INTERVIEW_RESULT", "INTERVIEW_ATTENDANCE").containsAll(actions);
        if (actions.contains("INTERVIEW_RESULT")) return false;
        if ("R03".equals(role)) return approved.getManagerEmployeeIds().contains(target)
                && Collections.disjoint(actions, List.of("APPLICATION_REGISTER", "RESUME_READ", "RESUME_REUSE",
                    "APPLICATION_ADVANCE", "INTERVIEW_SCHEDULE", "INTERVIEW_ATTENDANCE",
                    "OFFER_READ", "OFFER_CREATE", "SALARY_WRITE", "OFFER_ISSUE",
                    "OFFER_RESPOND", "OFFER_RELEASE", "OFFER_ARRIVAL"));
        return "R04".equals(role) && !actions.contains("OPENING_REASSIGN") && !actions.contains("OFFER_REASSIGN");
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
        var approved = policyFor(mapper.company(company, true));
        var ids = actor.equals(owner) ? List.of(actor) : List.of(actor, owner);
        return approved != null && approved.getDepartmentIds().contains(department)
                && approved.getMemberEmployeeIds().containsAll(ids)
                && directory.lockActiveEmployeeIds(ids).containsAll(ids)
                && directory.departmentNames(List.of(department)).containsKey(department);
    }

    private static boolean allowed(List<String> actions, List<String> fields, Approval approved) {
        return !actions.isEmpty() && new HashSet<>(actions).size() == actions.size()
                && new HashSet<>(fields).size() == fields.size()
                && ACTIONS.containsAll(actions) && FIELDS.containsAll(fields)
                && approved.getActions().containsAll(actions) && approved.getFields().containsAll(fields);
    }

    private static List<String> values(String csv) {
        return csv.isBlank() ? List.of() : List.of(csv.split(","));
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
