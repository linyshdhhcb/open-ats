package org.openats.modules.opening.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.modules.opening.dto.*;
import org.openats.modules.opening.api.ApplicationAccess;
import org.openats.modules.opening.api.OpeningDuty;
import org.openats.modules.opening.api.FlowCatalog;
import org.openats.modules.opening.api.FlowUsage;
import org.openats.modules.opening.entity.OpeningReceiptEntity;
import org.openats.modules.opening.mapper.OpeningMapper;
import org.openats.modules.opening.vo.*;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.openats.modules.recruiting.api.OpeningAccess.Grant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OpeningService implements ApplicationAccess, FlowUsage, org.openats.modules.opening.api.OfferTerms {
    private final org.openats.modules.opening.config.CareersPolicy careersPolicy;
    private final OpeningMapper mapper;
    private final org.openats.modules.opening.mapper.PublicationMapper publications;
    private final SeatService capacity;
    private final FlowCatalog flows;
    private static final String BIND = "OPENING_BIND_FLOW";
    private static final String MIGRATION_ACTION = "APPLICATION_MIGRATE";
    private static final String REVERT_ACTION = "APPLICATION_MIGRATE_REVERT";
    private final org.openats.modules.opening.mapper.JdMapper jd;
    private final CurrentStaff identity;
    private final OpeningAccess access;
    private final List<OpeningDuty> duties;
    private static final String PRIVATE_READ = "OPENING_CONFIDENTIAL_READ";
    private static final String PRIVACY = "OPENING_CONFIDENTIALITY";
    private static final String REASSIGN = "OPENING_REASSIGN";
    private static final List<String> CHANGES = List.of(PRIVACY, REASSIGN, BIND, "OPENING_FREEZE_SEAT",
            "OPENING_UNFREEZE_SEAT", "OPENING_CLOSE", "OPENING_REOPEN",
            "OPENING_REASSIGN_DISPOSITION", "OPENING_RESOLVE_DISPOSITION", "OPENING_REVISE_JD", "OPENING_STOP_INTAKE", "OPENING_RESUME_INTAKE");

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<PageResult<OpeningVO>> queryPage(OpeningQueryDTO input) {
        Long actor = identity.currentStaffId();
        if (actor == null) return denied();
        var scope = access.grants(input.getCompanyId(), actor).stream()
                .filter(g -> g.actions().contains("OPENING_READ"))
                .filter(g -> input.getDepartmentId() == null || g.permits(input.getDepartmentId(), "OPENING_READ"))
                .toList();
        if (scope.isEmpty()) return denied();
        long size = input.getPageSize();
        long total = mapper.count(input, scope);
        var rows = mapper.page(input, scope, (input.getPageNum() - 1L) * size);
        var page = new PageResult<OpeningVO>();
        page.setPageNum(input.getPageNum().longValue());
        page.setPageSize(size);
        page.setPages((total + size - 1) / size);
        page.setTotal(total);
        var revisions = flows.revisions(input.getCompanyId(),
                rows.stream().map(OpeningVO::getFlowRevisionId).distinct().toList());
        rows.forEach(row -> describe(row, scope, revisions.get(row.getFlowRevisionId())));
        capacity.describe(input.getCompanyId(), rows, false);
        markReassignment(input.getCompanyId(), rows);
        page.setList(rows);
        page.setEmptyFlag(rows.isEmpty());
        return ApiResponse.ok(page);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<OpeningVO> detail(Long id) {
        Long actor = identity.currentStaffId();
        var row = mapper.find(id, false);
        if (actor == null || row == null) return denied();
        var grants = access.grants(row.getCompanyId(), actor);
        if (!canRead(row, grants)) return denied();
        describe(row, grants, flows.revision(row.getCompanyId(), row.getFlowRevisionId()));
        if (!row.isConfidential() && identity.has("opening:reviseJD") && identity.has("opening:stopIntake")
                && mayPublish(row, grants)) {
            row.setPublishedForms(mapper.publishedForms(row.getCompanyId()));
        }
        markReassignment(row.getCompanyId(), List.of(row));
        row.setTimeline(mapper.timeline(id));
        row.setPeriods(mapper.periods(row.getCompanyId(), id, row.getAllowedActions().contains("OPENING_CLOSE")
                && identity.has("opening:close")));
        row.setJdHistory(jd.history(row.getCompanyId(), id));
        capacity.describe(row.getCompanyId(), List.of(row), true);
        return ApiResponse.ok(row);
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public List<ReportJob> reportJobs() {
        var actor = identity.currentStaffId();
        var grants = new java.util.HashMap<Long,List<Grant>>();
        var jobs = new java.util.ArrayList<ReportJob>();
        for (var row : mapper.reportJobs(actor)) {
            var visible = grants.computeIfAbsent(row.getCompanyId(), c -> access.grants(c,actor))
                    .stream().filter(g -> visible(row,g)).toList();
            if (visible.isEmpty()) continue;
            boolean detail = identity.has("report:detail") && identity.has("application:board")
                    && visible.stream().anyMatch(g -> !g.manager() && g.actions().contains("APPLICATION_READ"));
            jobs.add(new ReportJob(row.getOpeningId(),row.getCompanyId(),row.getDepartmentId(),row.getTitle(),detail));
        }
        return jobs;
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public Scope applicationScope(Long openingId, Operation operation) {
        Long actor = identity.currentStaffId();
        if (actor == null || openingId == null) return null;
        var row = mapper.find(openingId, false);
        if (row == null) return null;
        Long company = row.getCompanyId();
        Long department = row.getDepartmentId();
        boolean writing = switch (operation) {
            case MATERIAL, BOARD, PREVIEW_MIGRATION, PREVIEW_REVERT -> false;
            default -> true;
        };
        if (writing) {
            if (!access.lockForWrite(company, department, actor, actor)) return null;
            row = mapper.find(openingId, true);
            if (row == null || !company.equals(row.getCompanyId()) || !department.equals(row.getDepartmentId())) return null;
        }
        var readers = new java.util.ArrayList<Long>();
        for (var grant : access.grants(company, actor)) {
            if (grant.manager() || !grant.permits(department, operation == Operation.ISSUE ? "OFFER_READ" : "OPENING_READ")) continue;
            if (row.isConfidential() && (!grant.id().equals(row.getOwnerAssignmentId())
                    || !grant.actions().contains(PRIVATE_READ))) continue;
            boolean board = grant.actions().contains("APPLICATION_READ");
            boolean read = board && grant.actions().contains("RESUME_READ");
            boolean advance = board && grant.actions().contains("APPLICATION_ADVANCE");
            boolean permitted = switch (operation) {
                case REGISTER -> grant.actions().contains("APPLICATION_REGISTER");
                case MATERIAL -> read;
                case BOARD -> board;
                case ADVANCE -> advance;
                case PREVIEW_MIGRATION, MIGRATE -> mayMigrate(row, grant, MIGRATION_ACTION);
                case PREVIEW_REVERT, REVERT_FLOW -> mayMigrate(row, grant, REVERT_ACTION);
                case RETURN -> board && grant.actions().contains("APPLICATION_RETURN_STAGE");
                case PAUSE -> board && grant.actions().contains("APPLICATION_PAUSE");
                case RESUME -> board && grant.actions().contains("APPLICATION_RESUME");
                case WITHDRAW -> board && grant.actions().contains("APPLICATION_WITHDRAW");
                case ELIMINATE -> board && grant.actions().contains("APPLICATION_ELIMINATE");
                case REACTIVATE -> board && grant.actions().contains("APPLICATION_REACTIVATE");
                case ISSUE -> grant.actions().contains("OFFER_ISSUE");
                case DRAFT -> board && grant.actions().containsAll(List.of("OFFER_READ", "OFFER_CREATE", "SALARY_WRITE"));
                case SCHEDULE -> board && grant.actions().contains("INTERVIEW_SCHEDULE");
            };
            if (!permitted) continue;
            if (actor.equals(row.getOwnerEmployeeId()) && grant.id().equals(row.getOwnerAssignmentId())) {
                return new Scope(company, actor, grant.id(), read && grant.fields().contains("CONTACT"),
                        read && grant.actions().contains("RESUME_REUSE"), advance, false, List.of(), department,
                        acceptsRegistration(row), row.getFlowRevisionId(),
                        board && grant.actions().contains("INTERVIEW_SCHEDULE"),
                        board && grant.actions().containsAll(List.of("OFFER_READ", "OFFER_CREATE", "SALARY_WRITE")), grant.actions(), row.getLastClosedAt());
            }
            if (!writing) readers.add(grant.id());
        }
        if (readers.isEmpty()) return null;
        Long owner = row.getOwnerAssignmentId();
        boolean activeOwner = access.grants(company, row.getOwnerEmployeeId()).stream()
                .anyMatch(g -> g.id().equals(owner) && !g.manager() && g.permits(department, "OPENING_READ")
                        && g.actions().contains("APPLICATION_READ"));
        return activeOwner ? new Scope(company, actor, owner, false, false, false, true, List.copyOf(readers), department, false, null, false, false, List.of(), row.getLastClosedAt()) : null;
    }

    @Override
    public List<Long> scheduledOpenings(Long company, Long actor, List<Long> assignments) {
        if (assignments.isEmpty() || !actor.equals(identity.currentStaffId())) return List.of();
        var privateIds = access.grants(company, actor).stream()
                .filter(g -> g.actions().contains(PRIVATE_READ)).map(Grant::id).toList();
        return mapper.scheduledOpenings(company, actor, assignments, privateIds);
    }

    @Override
    public List<Long> confidentialOpenings(Long company) {
        return mapper.confidentialOpenings(company);
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public java.util.Set<Long> assigned(Scope scope, Long opening, String type, List<Long> ids) {
        return ids.isEmpty() || scope.restricted() ? java.util.Set.of()
                : java.util.Set.copyOf(mapper.assigned(scope, opening, type, ids));
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public boolean continues(Long company, Long opening, String type, Long object, Long assignment) {
        return mapper.continues(company, opening, type, object, assignment);
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public boolean lockSeat(Long company, Long opening, Long seat) {
        return capacity.lock(company, opening, seat);
    }

    @Override
    public java.util.Map<Long, PriorDuty> priorDuties(Long company, List<Long> offers) {
        return offers.isEmpty() ? java.util.Map.of() : mapper.priorDuties(company, offers).stream()
                .collect(java.util.stream.Collectors.toMap(PriorDuty::objectId, v -> v));
    }

    @Override
    public List<Terms> terms(List<Long> seats, boolean lock) {
        return capacity.terms(seats, lock);
    }

    private static boolean canRead(OpeningVO row, List<Grant> grants) {
        return grants.stream().anyMatch(g -> visible(row, g));
    }

    private static boolean visible(OpeningVO row, Grant g) {
        boolean owner = g.id().equals(row.getOwnerAssignmentId());
        return g.permits(row.getDepartmentId(), "OPENING_READ")
                && (row.isConfidential() ? owner && g.actions().contains(PRIVATE_READ) : owner || g.manager());
    }

    static boolean mayPublish(OpeningVO row, List<Grant> grants) {
        return grants.stream().anyMatch(g -> g.actions().contains("OPENING_STOP_INTAKE")
                && authorized(row, List.of(g), "OPENING_REVISE_JD") != null);
    }

    static Grant authorized(OpeningVO row, List<Grant> grants, String action) {
        return grants.stream().filter(g -> (visible(row, g) || (REASSIGN.equals(action) && row.isConfidential()
                && g.manager() && g.permits(row.getDepartmentId(),"OPENING_READ") && g.actions().contains(PRIVATE_READ)))
                && g.actions().contains(action))
                .filter(g -> !REASSIGN.equals(action) || g.manager())
                .filter(g -> !PRIVACY.equals(action) || g.actions().contains(PRIVATE_READ))
                .findFirst().orElse(null);
    }

    private static boolean mayMigrate(OpeningVO row, Grant grant, String action) {
        return !grant.manager() && grant.id().equals(row.getOwnerAssignmentId()) && visible(row, grant)
                && grant.actions().containsAll(List.of("APPLICATION_READ", "APPLICATION_ADVANCE", action));
    }

    private void describe(OpeningVO row, List<Grant> grants, FlowCatalog.Revision flow) {
        row.setPayRequired(careersPolicy.requiresPay(row.getOpeningId()));
        if (flow != null) {
            row.setFlowName(flow.name());
            row.setFlowVersion(flow.number());
        }
        var actions = new java.util.ArrayList<>(CHANGES.stream().filter(action -> authorized(row, grants, action) != null).toList());
        for (String action : List.of(MIGRATION_ACTION, REVERT_ACTION)) {
            if (grants.stream().anyMatch(grant -> mayMigrate(row, grant, action))) actions.add(action);
        }
        row.setAllowedActions(actions);
    }

    private void markReassignment(Long company, List<OpeningVO> rows) {
        if (rows.isEmpty()) return;
        var ids = rows.stream().map(OpeningVO::getOpeningId).toList();
        var paused = duties.stream().flatMap(d -> d.pausedOpenings(company, ids).stream())
                .collect(java.util.stream.Collectors.toSet());
        if (paused.isEmpty()) return;
        var handlers = access.activeAssignments(company, rows.stream().filter(row -> paused.contains(row.getOpeningId()))
                .map(OpeningVO::getOwnerAssignmentId).distinct().toList());
        for (var row : rows) {
            if (!paused.contains(row.getOpeningId())) continue;
            var g = handlers.get(row.getOwnerAssignmentId());
            row.setNeedsReassignment(g == null || g.manager() || !visible(row, g)
                    || !g.actions().containsAll(List.of("APPLICATION_READ", "APPLICATION_RESUME")));
        }
    }

    private boolean acceptsRegistration(OpeningVO row) {
        if (row.getPeriodId() == null || !"ACCEPTING".equals(row.getIntakeStatus())) return false;
        var flow = flows.revision(row.getCompanyId(), row.getFlowRevisionId());
        return flow != null && flow.published();
    }

    @Override
    public boolean accepting(Long company, Long revision) {
        return mapper.accepting(company, revision);
    }

    @Override
    public boolean mayBind(Long company, Long opening) {
        var actor = identity.currentStaffId();
        var row = mapper.find(opening, false);
        return actor != null && row != null && company.equals(row.getCompanyId())
                && authorized(row, access.grants(company, actor), BIND) != null;
    }

    private Long assignee(Long company, Long department, Long owner) {
        return access.grants(company, owner).stream().filter(g -> !g.manager() && g.permits(department, "OPENING_READ"))
                .map(Grant::id).max(Long::compareTo).orElse(null);
    }

    @Transactional
    public ApiResponse<OpeningReceiptVO> create(OpeningCreateDTO input) {
        Long actor = identity.currentStaffId();
        Long company = input.getCompanyId();
        Long dept = input.getDepartmentId();
        Long owner = input.getOwnerEmployeeId();
        if (actor == null || !access.lockForWrite(company, dept, actor, owner)) return denied();
        var grants = access.grants(company, actor);
        var creator = grants.stream().filter(g -> g.permits(dept, "OPENING_CREATE"))
                .filter(g -> input.getFlowRevisionId() == null || g.actions().contains(BIND)
                        && identity.has("opening:bindFlow") && identity.has("application:flowRead"))
                .filter(g -> !input.isConfidential() || (!g.manager() && actor.equals(owner)
                        && g.actions().containsAll(List.of(PRIVACY, PRIVATE_READ, "OPENING_READ"))))
                .findFirst().orElse(null);
        if (creator == null) return denied();
        Long assignment = input.isConfidential() ? creator.id() : assignee(company, dept, owner);
        if (assignment == null) return denied();

        var key = command(company, actor, "CREATE", input.getRequestId(), dept, input.getTitle(),
                input.getLocation(), owner, input.getSeatCount(), input.getTargetDate());
        // Plain, confidential and explicitly bound openings have distinct request identities.
        if (input.isConfidential()) key = command(company, actor, "CREATE", input.getRequestId(),
                key.getContentDigest(), true);
        if (input.getFlowRevisionId() != null) key = command(company, actor, "CREATE", input.getRequestId(),
                key.getContentDigest(), "FLOW", input.getFlowRevisionId());
        key.setAssignmentId(creator.id());
        var prior = mapper.receipt(key);
        if (prior != null) {
            var current = mapper.find(prior.getOpeningId(), false);
            // A create-only grant can recover the original receipt until responsibility changes.
            if (current == null || (!canRead(current, grants)
                    && (current.isConfidential() || !current.getVersion().equals(prior.getVersion())
                        || !current.getOwnerAssignmentId().equals(assignment)))) return denied();
            return replay(key, prior);
        }
        var flow = flows.revision(company, input.getFlowRevisionId());
        if (flow == null || !flow.published()) return denied();
        var row = new OpeningVO();
        row.setFlowRevisionId(flow.id());
        row.setCompanyId(company);
        row.setDepartmentId(dept);
        row.setTitle(input.getTitle().strip());
        row.setLocation(input.getLocation().strip());
        row.setOwnerEmployeeId(owner);
        row.setOwnerAssignmentId(assignment);
        row.setSeatCount(input.getSeatCount());
        row.setTargetDate(input.getTargetDate());
        row.setConfidential(input.isConfidential());
        requireCount(mapper.create(row, actor), 1);
        requireCount(mapper.startPeriod(row.getOpeningId(), creator.id()), 1);
        requireCount(mapper.addSeats(row.getOpeningId()), input.getSeatCount());
        key.setPeriodId(mapper.find(row.getOpeningId(), false).getPeriodId());
        return remember(key, row.getOpeningId(), 1L);
    }

    @Transactional
    public ApiResponse<OpeningReceiptVO> reassign(OpeningReassignDTO input) {
        Long actor = identity.currentStaffId();
        Long owner = input.getOwnerEmployeeId();
        if (actor == null || actor.equals(owner)) return denied();
        var subject = mapper.find(input.getOpeningId(), false);
        if (subject == null) return denied();
        Long company = subject.getCompanyId();
        Long dept = subject.getDepartmentId();
        // Lock company before opening, so concurrent revocation and handoff have a single order.
        if (!access.lockForWrite(company, dept, actor, owner)) return denied();
        var row = mapper.find(input.getOpeningId(), true);
        if (row == null || !company.equals(row.getCompanyId()) || !dept.equals(row.getDepartmentId())) return denied();
        var grant = authorized(row, access.grants(company, actor), REASSIGN);
        if (grant == null) return denied();
        var successor = successor(row, owner, row.isConfidential());
        if (successor == null) return denied();
        Long next = successor.id();
        var key = command(company, actor, "REASSIGN", input.getRequestId(), input.getOpeningId(),
                input.getPreviousAssignmentId(), owner, input.getExpectedVersion(), input.getReason());
        key.setAssignmentId(grant.id());
        var prior = mapper.receipt(key);
        if (prior != null) return replay(key, prior);
        if (!row.getVersion().equals(input.getExpectedVersion())
                || !row.getOwnerAssignmentId().equals(input.getPreviousAssignmentId())
                || row.getOwnerEmployeeId().equals(owner)) return conflict("请刷新职位并选择新的负责人");
        var blockers = blockers(row, successor, row.isConfidential());
        if (!blockers.isEmpty()) return conflict(blockers.get(0));
        key.setReason(input.getReason());
        key.setPeriodId(row.getPeriodId());
        requireCount(mapper.handoff(input, next, actor), 1);
        requireCount(mapper.changeOwner(input, next, actor), 1);
        var change = new OpeningDuty.Change(company, row.getOpeningId(), next, successor.manager(),
                successor.actions(), row.isConfidential());
        duties.forEach(duty -> duty.handoff(change));
        requireCount(mapper.changeSeats(row.getOpeningId()), row.getSeatCount());
        return remember(key, row.getOpeningId(), row.getVersion() + 1);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<OpeningPreviewVO> changePreview(OpeningPreviewDTO input) {
        var actor = identity.currentStaffId();
        var row = mapper.find(input.getOpeningId(), false);
        boolean moving = input.getOwnerEmployeeId() != null;
        if (input.getFlowRevisionId() != null) {
            if (moving || input.getPreviousAssignmentId() != null || input.getConfidential() != null
                    || actor == null || row == null || !identity.has("opening:bindFlow")
                    || !identity.has("application:flowRead") || !mayBind(row.getCompanyId(), row.getOpeningId()))
                return denied();
            if (!row.getVersion().equals(input.getExpectedVersion())) return conflict("请刷新职位后重新预览");
            var target = flows.revision(row.getCompanyId(), input.getFlowRevisionId());
            if (target == null || !target.published()) return denied();
            boolean allowed = !row.getFlowRevisionId().equals(target.id());
            return ApiResponse.ok(new OpeningPreviewVO(allowed, allowed ? List.of() : List.of("请选择不同的流程版本"),
                    row.getOwnerEmployeeId(), row.isConfidential()));
        }
        if (row == null || actor == null || moving != (input.getPreviousAssignmentId() != null)
                || moving == (input.getConfidential() != null) || actor.equals(input.getOwnerEmployeeId())) return denied();
        if (authorized(row, access.grants(row.getCompanyId(), actor), moving ? REASSIGN : PRIVACY) == null)
            return denied();
        if (!input.getExpectedVersion().equals(row.getVersion())
                || moving && !row.getOwnerAssignmentId().equals(input.getPreviousAssignmentId()))
            return conflict("职位已变化，请刷新后重新预览");
        boolean confidential = moving ? row.isConfidential() : input.getConfidential();
        Long owner = moving ? input.getOwnerEmployeeId() : row.getOwnerEmployeeId();
        Grant target = moving ? successor(row, owner, confidential) : incumbent(row, confidential);
        List<String> issues = blockers(row, target, confidential);
        if (moving ? owner.equals(row.getOwnerEmployeeId()) : confidential == row.isConfidential())
            issues = List.of("请选择不同的目标值");
        return ApiResponse.ok(new OpeningPreviewVO(issues.isEmpty(), issues, owner, confidential));
    }

    private Grant successor(OpeningVO row, Long owner, boolean confidential) {
        return access.grants(row.getCompanyId(), owner).stream()
                .filter(g -> !g.manager() && g.permits(row.getDepartmentId(), "OPENING_READ"))
                .filter(g -> !confidential || g.actions().contains(PRIVATE_READ))
                .max(java.util.Comparator.comparing(Grant::id)).orElse(null);
    }

    private Grant incumbent(OpeningVO row, boolean confidential) {
        return access.grants(row.getCompanyId(), row.getOwnerEmployeeId()).stream()
                .filter(g -> g.id().equals(row.getOwnerAssignmentId()))
                .filter(g -> g.permits(row.getDepartmentId(), "OPENING_READ"))
                .filter(g -> !confidential || g.actions().contains(PRIVATE_READ)).findFirst().orElse(null);
    }

    private List<String> blockers(OpeningVO row, Grant target, boolean confidential) {
        if (target == null) return List.of("负责人缺少有效分工或保密访问权限，请先完成授权或交接");
        var change = new OpeningDuty.Change(row.getCompanyId(), row.getOpeningId(), target.id(),
                target.manager(), target.actions(), confidential);
        return duties.stream().flatMap(duty -> duty.blockers(change).stream()).distinct().sorted().toList();
    }

    @Transactional
    public ApiResponse<OpeningReceiptVO> bindFlow(BindFlowDTO input) {
        var actor = identity.currentStaffId();
        var initial = mapper.find(input.getOpeningId(), false);
        if (actor == null || initial == null || !identity.has("application:flowRead")) return denied();
        var company = initial.getCompanyId();
        if (!access.lockForWrite(company, initial.getDepartmentId(), actor, actor)) return denied();
        var row = mapper.find(input.getOpeningId(), true);
        if (row == null || !company.equals(row.getCompanyId())
                || !initial.getDepartmentId().equals(row.getDepartmentId())) return denied();
        var grant = authorized(row, access.grants(company, actor), BIND);
        if (grant == null) return denied();
        var key = command(company, actor, "BIND_FLOW", input.getRequestId(), input.getOpeningId(),
                input.getExpectedVersion(), input.getFlowRevisionId());
        key.setAssignmentId(grant.id());
        var prior = mapper.receipt(key);
        if (prior != null) return replay(key, prior);
        var target = flows.revision(company, input.getFlowRevisionId());
        if (target == null || !target.published()) return denied();
        if (!row.getVersion().equals(input.getExpectedVersion()) || row.getPeriodId() == null
                || row.getFlowRevisionId().equals(target.id())) return conflict("请刷新职位并选择其他已发布版本");
        key.setPeriodId(row.getPeriodId());
        key.setResultType("FLOW");
        key.setResultId(target.id());
        key.setResultVersion(target.number().longValue());
        requireCount(mapper.bindFlow(row.getOpeningId(), target.id(), row.getVersion()), 1);
        return remember(key, row.getOpeningId(), row.getVersion() + 1);
    }

    @Transactional
    public ApiResponse<OpeningReceiptVO> setConfidentiality(OpeningChangeDTO input) {
        return change(input, PRIVACY, "SET_CONFIDENTIALITY", null);
    }

    @Transactional
    public ApiResponse<OpeningReceiptVO> stopIntake(OpeningChangeDTO input) {
        return change(input, "OPENING_STOP_INTAKE", "STOP_INTAKE", "STOPPED");
    }

    @Transactional
    public ApiResponse<OpeningReceiptVO> resumeIntake(OpeningChangeDTO input) {
        return change(input, "OPENING_RESUME_INTAKE", "RESUME_INTAKE", "ACCEPTING");
    }

    private ApiResponse<OpeningReceiptVO> change(OpeningChangeDTO input, String action, String command, String status) {
        var actor = identity.currentStaffId();
        var subject = mapper.find(input.getOpeningId(), false);
        if (actor == null || subject == null || (status == null) != (input.getConfidential() != null)) return denied();
        Long company = subject.getCompanyId();
        Long dept = subject.getDepartmentId();
        if (!access.lockForWrite(company, dept, actor, subject.getOwnerEmployeeId())) return denied();
        var row = mapper.find(input.getOpeningId(), true);
        if (row == null || !company.equals(row.getCompanyId()) || !dept.equals(row.getDepartmentId())) return denied();
        var grant = authorized(row, access.grants(company, actor), action);
        if (grant == null) return denied();
        var key = command(company, actor, command, input.getRequestId(), row.getOpeningId(),
                input.getExpectedVersion(), input.getConfidential(), input.getReason());
        key.setAssignmentId(grant.id());
        var prior = mapper.receipt(key);
        if (prior != null) return replay(key, prior);
        if (!row.getVersion().equals(input.getExpectedVersion()) || row.getPeriodId() == null
                || "CLOSED".equals(row.getIntakeStatus())) return conflict("职位已变化或未开放，请刷新后重试");
        key.setPeriodId(row.getPeriodId());
        key.setReason(input.getReason());
        if (status == null) {
            boolean target = input.getConfidential();
            if (row.isConfidential() == target) return conflict("职位保密范围未变化");
            var issues = blockers(row, incumbent(row, target), target);
            if (!issues.isEmpty()) return conflict(issues.get(0));
            row.setConfidential(target);
        } else {
            if (status.equals(row.getIntakeStatus())) return conflict("职位收件状态未变化");
            if ("ACCEPTING".equals(status)) {
                var flow = flows.revision(company, row.getFlowRevisionId());
                if (flow == null || !flow.published()) return conflict("请先绑定已发布的流程");
            }
            key.setBeforeStatus(row.getIntakeStatus());
            key.setAfterStatus(status);
            row.setIntakeStatus(status);
        }
        requireCount(mapper.updateStatus(row), 1);
        if (row.isConfidential()) publications.withdraw(row.getOpeningId(), actor);
        return remember(key, row.getOpeningId(), row.getVersion() + 1);
    }

    private static void requireCount(int actual, int expected) {
        if (actual != expected) throw new IllegalStateException("职位与名额写入数量不一致");
    }

    static OpeningReceiptEntity command(Long company, Long actor, String command, String request, Object... parts) {
        var key = new OpeningReceiptEntity();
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

    private ApiResponse<OpeningReceiptVO> remember(OpeningReceiptEntity key, Long opening, Long version) {
        key.setOpeningId(opening);
        key.setVersion(version);
        requireCount(mapper.remember(key), 1);
        return replay(key, key);
    }

    private ApiResponse<OpeningReceiptVO> replay(OpeningReceiptEntity key, OpeningReceiptEntity prior) {
        if (prior.getAssignmentId() != null && !prior.getAssignmentId().equals(key.getAssignmentId())) return denied();
        if (!key.getContentDigest().equals(prior.getContentDigest())) return conflict("请求编号已用于其他内容");
        var seats = mapper.seats(prior.getOpeningId()).stream().map(SeatVO::getSeatId).toList();
        return ApiResponse.ok(new OpeningReceiptVO(prior.getOpeningId(), seats, prior.getVersion()));
    }

    private static <T> ApiResponse<T> denied() {
        return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
    }

    private static <T> ApiResponse<T> conflict(String message) {
        return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR, message);
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void recordArrival(Long company, Long opening, Long onboarding, java.time.Instant recorded) {
        capacity.arrival(company, opening, onboarding, recorded);
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void reviseOccupied(Long company, Long opening, Long seat) {
        requireCount(mapper.reviseOccupied(company, opening, seat), 1);
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public Reservation occupy(Terms seat, Long offerId, Long contentVersion) {
        if (!"OPEN".equals(seat.status()) || !seat.ownerId().equals(identity.currentStaffId()) || mapper.occupy(seat) != 1) return null;
        var reservation = mapper.reserve(seat, offerId, contentVersion);
        if (reservation == null) throw new IllegalStateException("名额占用写入失败");
        return reservation;
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public boolean frozen(Long seat) { return mapper.frozenForOffer(seat); }

    @Override
    public boolean active(Claim claim) {
        return mapper.active(claim) != null;
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void settle(Claim claim, boolean fill) {
        if (mapper.settle(claim, fill ? "FILLED" : "OPEN") != 1 || (!fill && mapper.release(claim) != 1)) {
            throw new IllegalStateException("占用轮次已变更");
        }
    }
}
