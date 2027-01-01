package org.openats.modules.interview.service;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.modules.application.api.InterviewAccess;
import org.openats.modules.application.api.Questionnaires;
import org.openats.modules.application.api.Questionnaires.Snapshot;
import org.openats.modules.interview.dto.*;
import org.openats.modules.interview.entity.InterviewEntity;
import org.openats.modules.interview.entity.InterviewReceiptEntity;
import org.openats.modules.interview.mapper.InterviewMapper;
import org.openats.modules.interview.mapper.InterviewMapper.Visibility;
import org.openats.modules.interview.vo.InterviewReceiptVO;
import org.openats.modules.interview.vo.InterviewVO;
import org.openats.modules.interview.vo.ReviewSummaryVO;
import org.openats.modules.opening.api.ApplicationAccess;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.openats.modules.recruiting.api.OpeningAccess.Grant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InterviewService implements org.openats.modules.application.api.Booking {
    @Override
    public List<Integer> cancelledRounds(Long application) {
        return application == null ? List.of() : mapper.cancelledRounds(application);
    }

    @Override
    public List<Option> options(Long application) {
        if (application == null) return List.of();
        return mapper.options(application).stream().map(slot -> new Option(slot.optionId(), slot.startsAt(),
                slot.endsAt(), slot.zoneId(), slot.location(), slot.selected(), slot.roundNo(), slot.arrangementVersion())).toList();
    }

    @Override
    @Transactional
    public boolean choose(Long application, Long option, Long previous) {
        return choose(application, option, previous, null);
    }

    @Override
    @Transactional
    public boolean choose(Long application, Long option, Long previous, Long version) {
        if (mapper.lockBookingCompany(application, option) == null) return false;
        Long interview = mapper.lockBooking(application, option);
        if (interview == null) return false;
        var slot = mapper.slot(option);
        if (slot == null || (version != null && version != slot.arrangementVersion())) return false;
        var current = mapper.selected(interview);
        if (option.equals(current)) return true;
        if (!Objects.equals(current, previous) || mapper.overlaps(slot.companyId(), application,
                mapper.participants(interview), interview, slot.startsAt(), slot.endsAt())) return false;
        mapper.clearBooking(interview);
        requireOne(mapper.selectBooking(option));
        requireOne(mapper.reschedule(interview, option));
        mapper.invalidateParticipationVersions(interview);
        return true;
    }

    @Override
    @Transactional
    public boolean cancelSelected(Long application, Long option, long version) {
        if (mapper.lockBookingCompany(application, option) == null) return false;
        Long interview = mapper.lockBooking(application, option);
        if (interview == null || !option.equals(mapper.selected(interview))) return false;
        var slot = mapper.slot(option);
        if (slot == null || slot.arrangementVersion() != version) return false;
        requireOne(mapper.cancel(interview));
        mapper.retireOptions(interview);
        mapper.invalidateParticipationVersions(interview);
        return true;
    }

    private static final DateTimeFormatter LOCAL = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss")
            .withResolverStyle(ResolverStyle.STRICT);
    static final List<String> SCHEDULER = List.of("OPENING_READ", "APPLICATION_READ", "INTERVIEW_SCHEDULE");
    private final CurrentStaff identity;
    private final Questionnaires forms;
    private final InterviewMapper mapper;
    private final InterviewAccess applications;
    private final ApplicationAccess openings;
    private final OpeningAccess recruiting;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<PageResult<InterviewVO>> queryPage(InterviewQueryDTO input) {
        Long actor = identity.currentStaffId();
        if (actor == null) return denied();
        if (input.getFrom() != null && input.getTo() != null && !input.getFrom().isBefore(input.getTo())) {
            return invalid("结束时间应晚于开始时间");
        }
        var grants = recruiting.grants(input.getCompanyId(), actor);
        var visibility = visibility(input.getCompanyId(), actor, grants);
        if (visibility.schedulers().isEmpty() && visibility.interviewers().isEmpty()) return denied();
        int size = input.getPageSize();
        long total = mapper.count(input, visibility);
        var rows = mapper.page(input, visibility, (input.getPageNum() - 1L) * size);
        var page = new PageResult<InterviewVO>();
        page.setPageNum(input.getPageNum().longValue());
        page.setPageSize((long) size);
        page.setPages((total + size - 1) / size);
        page.setTotal(total);
        page.setEmptyFlag(rows.isEmpty());
        var visits = applications.visits(input.getCompanyId(), rows.stream().map(InterviewEntity::getVisitId).toList());
        var definitions = forms.snapshots(input.getCompanyId(),"INTERVIEW",rows.stream()
                .map(InterviewEntity::getFormRevisionId).filter(Objects::nonNull).distinct().toList());
        page.setList(rows.stream().map(r -> view(r, actor, grants, visibility.openings(), visits.get(r.getVisitId()),
                r.getFormRevisionId()==null ? null : definitions.get(r.getFormRevisionId()))).toList());
        return ApiResponse.ok(page);
    }

    private Visibility visibility(Long company, Long actor, List<Grant> grants) {
        var schedulers = grants.stream().filter(g -> g.actions().containsAll(SCHEDULER)).map(Grant::id).toList();
        var interviewers = grants.stream().filter(g -> g.actions().contains("INTERVIEW_RESULT")).map(Grant::id).toList();
        return new Visibility(actor, schedulers, openings.scheduledOpenings(company, actor, schedulers), interviewers);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<ReviewSummaryVO> reviewSummary(Long interview) {
        Long actor = identity.currentStaffId();
        if (actor == null) return denied();
        Long company = mapper.companyOfInterview(interview);
        if (company == null) return denied();
        var scope = mapper.summaryScope(interview, visibility(company, actor, recruiting.grants(company, actor)));
        boolean owner = "OWNER".equals(scope);
        if (!owner && !"SCORER".equals(scope)) return denied();
        var entries = mapper.reviewEntries(company, interview, actor, owner);
        var submitted = entries.stream().filter(ReviewSummaryVO.Entry::submitted).toList();
        boolean complete = entries.stream().allMatch(e -> e.submitted() || e.waived());
        boolean unlocked = complete && (owner || mapper.peerSharing(interview));
        var visible = owner ? entries : submitted;
        if (!unlocked) {
            if (!owner) visible = submitted.stream().filter(e -> e.interviewerEmployeeId() == actor.longValue()).toList();
            else visible = entries.stream().map(e -> new ReviewSummaryVO.Entry(e.participationId(),
                    e.interviewerEmployeeId(),e.interviewerName(),e.submitted(),e.waived(),null,null,null,null,
                    e.waiverReason(),e.waivedBy(),e.waivedAt())).toList();
        }
        return ApiResponse.ok(new ReviewSummaryVO(entries.size(), submitted.size(), visible,
                owner && !complete ? List.of() : mapper.corrections(company,interview,actor,owner)));
    }

    private InterviewVO view(InterviewEntity row, Long actor, List<Grant> grants, List<Long> owned,
            org.openats.modules.application.api.VisitAccess.Visit visit, Snapshot questionnaire) {
        boolean current = visit != null && visit.current() && visit.schedule();
        boolean recordable = visit != null && visit.canRecordInterview();
        boolean mine = actor.equals(row.getInterviewerEmployeeId()) && actorIsScorer(row)
                && permitted(grants, row.getInterviewerAssignmentId(), row.getDepartmentId(), "INTERVIEW_RESULT");
        boolean owner = "OWNER".equals(row.getSummaryScope());
        boolean canReadSummary = owner || "SCORER".equals(row.getSummaryScope());
        boolean attended = "PRESENT".equals(row.getAttendance());
        boolean evaluated = row.getEvaluatedAt() != null && (mine || canReadSummary);
        boolean canAttend = "PENDING".equals(row.getAttendance()) && !row.getStartsAt().isAfter(Instant.now())
                && recorder(grants, owned, row) != null;
        return new InterviewVO(row.getInterviewId(), row.getParticipationId(), row.getApplicationId(),
                row.getOpeningId(), row.getInterviewerEmployeeId(), row.getCandidateName(), row.getOpeningTitle(),
                row.getInterviewerName(), row.getStartsAt(), row.getEndsAt(),
                row.getZoneId(), row.getLocalDate(), row.getLocation(), row.getAttendance(), row.getActualAt(),
                evaluated, mine ? row.getConclusion() : null, mine ? row.getEvaluatedAt() : null, row.getVersion(),
                recordable && canAttend, recordable && mine && attended && !evaluated && !row.isWaived(), row.getVisitId(),
                visit == null ? null : visit.flowVersion(), current, visit != null && visit.issuedVisit(), row.getRoundNo(), row.getParticipantRole(),
                row.getArrangementVersion(), current && owned.contains(row.getOpeningId())
                        && List.of("PENDING", "INVITED").contains(row.getAttendance()), canReadSummary,
                row.isWaived() && (mine || owner),mine ? questionnaire : null,
                mine && evaluated && questionnaire!=null ? forms.read(row.getFormAnswers()) : null,
                mine && !evaluated && row.getDraft()!=null ? forms.read(row.getDraft()) : null,
                recordable && mine && attended && evaluated && !row.isWaived());
    }

    @Transactional
    public ApiResponse<InterviewReceiptVO> schedule(ScheduleDTO input) {
        var subject = applications.lockForSchedule(input.getApplicationId());
        if (subject == null) return denied();
        Long company = subject.companyId();
        Long actor = subject.actorId();
        Long interviewer = input.getInterviewerEmployeeId();
        int round = input.getRoundNo() == null ? 1 : input.getRoundNo();
        var members = new LinkedHashMap<Long, String>();
        members.put(interviewer, "SCORER");
        if (!addMembers(members, input.getAdditionalScorers(), "SCORER")
                || !addMembers(members, input.getObservers(), "OBSERVER")) return invalid("参与人重复");
        boolean extended = round != 1 || members.size() > 1;
        if (!recruiting.lockForWrite(company, List.of(subject.departmentId()), List.copyOf(members.keySet()))) return denied();
        var assignments = new HashMap<Long, Long>();
        for (Long employee : members.keySet()) {
            var grant = recruiting.grants(company, employee).stream()
                    .filter(g -> g.permits(subject.departmentId(), "INTERVIEW_RESULT"))
                    .map(Grant::id).max(Long::compareTo);
            if (grant.isEmpty()) return denied();
            assignments.put(employee, grant.get());
        }
        var row = new InterviewEntity();
        try {
            if (!ZoneId.getAvailableZoneIds().contains(input.getZoneId())) return invalid("请选择有效时区");
            ZoneId zone = ZoneId.of(input.getZoneId());
            var start = LocalDateTime.parse(input.getStartLocal(), LOCAL);
            var end = LocalDateTime.parse(input.getEndLocal(), LOCAL);
            row.setStartsAt(resolve(zone, start, input.getStartOffset()));
            row.setEndsAt(resolve(zone, end, input.getEndOffset()));
            row.setZoneId(zone.getId());
            row.setLocalDate(start.toLocalDate());
        } catch (DateTimeException wrongTime) {
            return invalid("请核对当地时间及夏令时偏移，重叠时间须明确选择偏移");
        }
        if (!row.getStartsAt().isBefore(row.getEndsAt())) return invalid("结束时间应晚于开始时间");
        var key = command(company, actor, subject.assignmentId(), "SCHEDULE", input.getRequestId(),
                input.getApplicationId(), input.getExpectedVersion(), interviewer, input.getStartLocal(),
                input.getEndLocal(), input.getStartOffset(), input.getEndOffset(), input.getZoneId(), input.getLocation());
        var options = new java.util.TreeSet<Instant>();
        if (input.getAlternatives() != null && !input.getAlternatives().isEmpty()) {
            options.add(row.getStartsAt());
            try {
                for (String value : input.getAlternatives())
                    options.add(resolve(ZoneId.of(row.getZoneId()), LocalDateTime.parse(value, LOCAL), null));
            } catch (DateTimeException ex) {
                return invalid("请核对备选时间和时区");
            }
            if (options.size() != input.getAlternatives().size()+1 || !options.first().isAfter(Instant.now()))
                return invalid("备选时段应在未来且不能重复");
            key.setContentDigest(command(company, actor, subject.assignmentId(), "SCHEDULE", input.getRequestId(), key.getContentDigest(), options).getContentDigest());
        }
        if (extended) key = command(company, actor, subject.assignmentId(), "SCHEDULE", input.getRequestId(),
                key.getContentDigest(), round, new TreeMap<>(members));
        key = command(company, actor, subject.assignmentId(), "SCHEDULE", input.getRequestId(),
                2, key.getContentDigest(), input.getFlowVersion(), input.getVisitId());
        row.setPeerSharing(input.isPeerSharing());
        if (input.isPeerSharing()) key = command(company, actor, subject.assignmentId(), "SCHEDULE", input.getRequestId(),
                key.getContentDigest(), "SHARE_AFTER_ALL");
        key.setDigestVersion(2);
        var prior = mapper.receipt(key);
        if (prior != null) return replay(key, prior);
        if (!input.getExpectedVersion().equals(subject.version()) || subject.visitId() == null
                || !input.getFlowVersion().equals(subject.flowVersion()) || !input.getVisitId().equals(subject.visitId()))
            return invalid("请刷新应聘并确认当前面试访问");
        if (mapper.paused(subject.visitId())) return invalid("当前阶段不可排期");
        if (options.isEmpty() && row.getStartsAt().isAfter(Instant.now()) && mapper.overlaps(company,
                input.getApplicationId(), List.copyOf(members.keySet()), 0L, row.getStartsAt(), row.getEndsAt()))
            return invalid("面试时段冲突");
        row.setVisitId(subject.visitId());
        row.setCompanyId(company);
        row.setApplicationId(input.getApplicationId());
        row.setOpeningId(subject.openingId());
        row.setDepartmentId(subject.departmentId());
        row.setLocation(input.getLocation().strip());
        row.setScheduledBy(actor);
        row.setSchedulerAssignmentId(subject.assignmentId());
        row.setInterviewerEmployeeId(interviewer);
        row.setRoundNo(round);
        if (mapper.schedule(row) != 1) return invalid("请刷新并选择下一轮次");
        Long primaryParticipation = null;
        for (var member : members.entrySet()) {
            row.setInterviewerEmployeeId(member.getKey());
            row.setInterviewerAssignmentId(assignments.get(member.getKey()));
            row.setParticipantRole(member.getValue());
            requireOne(mapper.participate(row));
            if (member.getKey().equals(interviewer)) primaryParticipation = row.getParticipationId();
        }
        row.setParticipationId(primaryParticipation);
        for (Instant start : options) mapper.addOption(row.getInterviewId(), start);
        return remember(key, row, 1L);
    }

    @Transactional
    public ApiResponse<Long> arrangement(ArrangementDTO input) {
        var subject = mapper.subject(input.getParticipationId());
        if (subject == null) return denied();
        // Same company / opening / application lock order as initial scheduling.
        var scope = openings.applicationScope(subject.getOpeningId(), ApplicationAccess.Operation.SCHEDULE);
        if (scope == null || scope.restricted() || !scope.companyId().equals(subject.getCompanyId())) return denied();
        var row = mapper.lock(input.getParticipationId());
        if (row == null) return denied();
        var visit = applications.visits(scope.companyId(), List.of(row.getVisitId())).get(row.getVisitId());
        if (visit == null || !visit.current() || !visit.schedule()) return invalid("当前阶段不可排期");
        boolean cancel = input.getAction() == ArrangementDTO.Action.CANCEL;
        if (cancel && (input.getStartLocal() != null || input.getStartOffset() != null || input.getZoneId() != null))
            return invalid("取消操作不能包含新时段");
        if (cancel && "CANCELLED".equals(row.getAttendance()) && input.getExpectedVersion() == row.getArrangementVersion()-1)
            return ApiResponse.ok(row.getArrangementVersion());
        if (!input.getExpectedVersion().equals(row.getArrangementVersion())
                || !List.of("PENDING", "INVITED").contains(row.getAttendance()))
            return invalid("面试安排已变化，请刷新");
        Long interview = row.getInterviewId();
        if (cancel) {
            requireOne(mapper.cancel(interview));
            mapper.retireOptions(interview);
        } else {
            if (visit.withdrawalPending() || mapper.paused(row.getVisitId())) return invalid("当前阶段不可排期");
            if (input.getStartLocal() == null || input.getZoneId() == null
                    || !ZoneId.getAvailableZoneIds().contains(input.getZoneId())) return invalid("请选择有效时区");
            Instant start;
            try {
                start = resolve(ZoneId.of(input.getZoneId()), LocalDateTime.parse(input.getStartLocal(), LOCAL),
                        input.getStartOffset());
            } catch (DateTimeException ex) {
                return invalid("请核对当地时间及夏令时偏移，重叠时间须明确选择偏移");
            }
            Instant end = start.plus(Duration.between(row.getStartsAt(), row.getEndsAt()));
            if (!start.isAfter(Instant.now()) || mapper.overlaps(scope.companyId(), row.getApplicationId(),
                    mapper.participants(interview), interview, start, end)) return invalid("面试时段冲突");
            requireOne(mapper.move(interview, start, end, input.getZoneId(), scope.assignmentId()));
            mapper.retireOptions(interview);
            mapper.addOption(interview, start);
        }
        mapper.invalidateParticipationVersions(interview);
        return ApiResponse.ok(row.getArrangementVersion()+1);
    }

    private static boolean addMembers(Map<Long, String> members, List<Long> employees, String role) {
        if (employees == null) return true;
        for (Long employee : employees) if (members.putIfAbsent(employee, role) != null) return false;
        return true;
    }

    private static Instant resolve(ZoneId zone, LocalDateTime local, String supplied) {
        var offsets = zone.getRules().getValidOffsets(local);
        if (local.getYear() < 1 || offsets.isEmpty() || (offsets.size() > 1 && supplied == null)) {
            throw new DateTimeException("Invalid or ambiguous local time");
        }
        ZoneOffset offset = supplied == null ? offsets.get(0) : ZoneOffset.of(supplied);
        if (!offsets.contains(offset)) throw new DateTimeException("Invalid offset");
        return local.toInstant(offset);
    }

    @Transactional
    public ApiResponse<InterviewReceiptVO> result(InterviewResultDTO input) {
        Long actor = identity.currentStaffId();
        if (actor == null) return denied();
        var subject = mapper.subject(input.getParticipationId());
        if (subject == null || ("EVALUATION".equals(input.getOperation()) && !actor.equals(subject.getInterviewerEmployeeId()))) {
            return denied();
        }
        Long company = subject.getCompanyId();
        // Serialize with role revocation and opening handoff before locking the participation.
        if (!recruiting.lockForWrite(company, subject.getDepartmentId(), actor, actor)) return denied();
        var row = mapper.lock(input.getParticipationId());
        if (row == null || !company.equals(row.getCompanyId())) return denied();
        var grants = recruiting.grants(company, actor);
        boolean attendance = "ATTENDANCE".equals(input.getOperation());
        Long assignment;
        String answers = "{}";
        boolean correcting = input.getCorrectionReason()!=null;
        if ((correcting && (input.isDraft() || input.getCorrectionReason().isBlank()))
                || (attendance && (input.isDraft() || correcting))) return invalid("请核对更正原因和办理类型");
        if (attendance) {
            if (input.getFormRevisionId()!=null || input.getFormAnswers()!=null) return invalid("请核对出席状态和实际面试时间");
            var owned = openings.scheduledOpenings(company, actor, List.of(row.getOwnerAssignmentId()));
            assignment = recorder(grants, owned, row);
            if (assignment == null) return denied();
            if ("INVITED".equals(row.getAttendance())) return invalid("候选人尚未确认面试时段");
            boolean present = "PRESENT".equals(input.getAttendance());
            if (input.getConclusion() != null || input.getPrivateNote() != null || input.getScore() != null
                    || input.getAttendance() == null || present != (input.getActualAt() != null)
                    || row.getStartsAt().isAfter(Instant.now()) || (present && input.getActualAt().isAfter(Instant.now()))) {
                return invalid("请核对出席状态和实际面试时间");
            }
        } else {
            assignment = row.getInterviewerAssignmentId();
            if (!actorIsScorer(row) || !actor.equals(row.getInterviewerEmployeeId())
                    || !permitted(grants, assignment, row.getDepartmentId(), "INTERVIEW_RESULT")) return denied();
            if (input.getAttendance() != null || input.getActualAt() != null || (!input.isDraft() && (input.getConclusion() == null
                    || input.getConclusion().isBlank()))) return invalid("请仅提交本人评价");
            if (!input.isDraft() && input.getScore() == null) return invalid("请选择 1 至 5 分");
            if (input.getPrivateNote() != null && input.getPrivateNote().isBlank())
                return invalid("私密备注须与评分一起提交");
            var id = row.getFormRevisionId();
            var form = id==null ? null : forms.snapshots(company,"INTERVIEW",List.of(id)).get(id);
            try {
                answers = forms.answers("INTERVIEW",form,input.getFormRevisionId(),input.getFormAnswers(),!input.isDraft());
            } catch (IllegalArgumentException invalid) {
                return invalid(invalid.getMessage());
            }
        }
        var key = command(company, actor, assignment, input.getOperation(), input.getRequestId(),
                input.getParticipationId(), input.getExpectedVersion(), input.getAttendance(),
                input.getActualAt(), input.getConclusion());
        if (!attendance) {
            key = command(company, actor, assignment, input.getOperation(), input.getRequestId(),
                    key.getContentDigest(), input.getScore(), input.getPrivateNote());
        }
        if (input.getFormRevisionId()!=null)
            key = command(company,actor,assignment,input.getOperation(),input.getRequestId(),
                    key.getContentDigest(),input.getFormRevisionId(),answers);
        if (input.isDraft() || correcting) key = command(company,actor,assignment,input.getOperation(),input.getRequestId(),
                key.getContentDigest(),input.isDraft(),input.getCorrectionReason());
        var prior = mapper.receipt(key);
        if (prior != null) return replay(key, prior);
        var visit = applications.visits(company, List.of(row.getVisitId())).get(row.getVisitId());
        if (visit == null || !visit.canRecordInterview()) return invalid("原面试访问已结束");
        if (correcting || input.isDraft()) {
            int updated = correcting ? mapper.correct(input,actor,answers) : mapper.draft(input,actor,answers);
            if (updated!=1) return invalid("参面状态或版本已变化，请刷新日程");
            return remember(key,row,input.getExpectedVersion()+1);
        }
        int changed = attendance ? mapper.attend(input, actor) : mapper.markEvaluated(input, actor);
        if (changed < 1) return invalid("参面状态或版本已变化，请刷新日程");
        if (!attendance) requireOne(mapper.evaluate(input, actor, answers));
        return remember(key, row, input.getExpectedVersion() + 1);
    }

    private static boolean actorIsScorer(InterviewEntity row) {
        return "SCORER".equals(row.getParticipantRole());
    }

    private static Long recorder(List<Grant> grants, List<Long> owned, InterviewEntity row) {
        Long scheduler = row.getOwnerAssignmentId();
        Long interviewer = row.getInterviewerAssignmentId();
        Long dept = row.getDepartmentId();
        if (owned.contains(row.getOpeningId()) && permitted(grants, scheduler, dept, "INTERVIEW_ATTENDANCE")
                && grants.stream().anyMatch(g -> scheduler.equals(g.id()) && g.actions().containsAll(SCHEDULER))) return scheduler;
        return actorIsScorer(row) && permitted(grants, interviewer, dept, "INTERVIEW_ATTENDANCE") ? interviewer : null;
    }

    private static boolean permitted(List<Grant> grants, Long assignment, Long dept, String action) {
        return grants.stream().anyMatch(g -> assignment.equals(g.id()) && g.permits(dept, action));
    }

    private static InterviewReceiptEntity command(Long company, Long actor, Long assignment, String command,
                                                   String requestId, Object... parts) {
        var key = new InterviewReceiptEntity();
        key.setCompanyId(company);
        key.setActorId(actor);
        key.setAssignmentId(assignment);
        key.setCommand(command);
        key.setRequestId(requestId);
        key.setContentDigest(InterviewDigest.of(parts));
        return key;
    }

    private ApiResponse<InterviewReceiptVO> remember(InterviewReceiptEntity key, InterviewEntity row, Long version) {
        key.setInterviewId(row.getInterviewId());
        key.setParticipationId(row.getParticipationId());
        key.setVersion(version);
        requireOne(mapper.remember(key));
        return replay(key, key);
    }

    private static ApiResponse<InterviewReceiptVO> replay(InterviewReceiptEntity key, InterviewReceiptEntity prior) {
        if (!key.getAssignmentId().equals(prior.getAssignmentId())) return denied();
        if (!key.getDigestVersion().equals(prior.getDigestVersion())
                || !key.getContentDigest().equals(prior.getContentDigest())) return invalid("请求编号已用于其他内容");
        return ApiResponse.ok(new InterviewReceiptVO(prior.getInterviewId(), prior.getParticipationId(), prior.getVersion()));
    }

    private static void requireOne(int count) {
        if (count != 1) throw new IllegalStateException("面试记录不完整");
    }

    private static <T> ApiResponse<T> denied() {
        return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
    }

    private static <T> ApiResponse<T> invalid(String message) {
        return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR, message);
    }
}
