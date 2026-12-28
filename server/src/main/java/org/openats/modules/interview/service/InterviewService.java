package org.openats.modules.interview.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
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
import org.openats.modules.interview.dto.*;
import org.openats.modules.interview.entity.InterviewEntity;
import org.openats.modules.interview.entity.InterviewReceiptEntity;
import org.openats.modules.interview.mapper.InterviewMapper;
import org.openats.modules.interview.mapper.InterviewMapper.Visibility;
import org.openats.modules.interview.vo.InterviewReceiptVO;
import org.openats.modules.interview.vo.InterviewVO;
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
    public List<Option> options(Long application) {
        if (application == null) return List.of();
        return mapper.options(application).stream().map(slot -> new Option(slot.optionId(), slot.startsAt(),
                slot.endsAt(), slot.zoneId(), slot.location(), slot.selected())).toList();
    }

    @Override
    @Transactional
    public boolean choose(Long application, Long option, Long previous) {
        Long interview = mapper.lockBooking(application, option);
        if (interview == null) return false;
        var current = mapper.selected(interview);
        if (option.equals(current)) return true;
        if (!java.util.Objects.equals(current, previous) || mapper.conflict(interview, option)) return false;
        mapper.clearBooking(interview);
        requireOne(mapper.selectBooking(option));
        requireOne(mapper.reschedule(interview, option));
        return true;
    }

    private static final DateTimeFormatter LOCAL = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final List<String> SCHEDULER = List.of("OPENING_READ", "APPLICATION_READ", "INTERVIEW_SCHEDULE");
    private final CurrentStaff identity;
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
        var schedulers = grants.stream().filter(g -> g.actions().containsAll(SCHEDULER)).map(Grant::id).toList();
        var interviewers = grants.stream().filter(g -> g.actions().contains("INTERVIEW_RESULT")).map(Grant::id).toList();
        if (schedulers.isEmpty() && interviewers.isEmpty()) return denied();
        var owned = openings.scheduledOpenings(input.getCompanyId(), actor, schedulers);
        var visibility = new Visibility(actor, schedulers, owned, interviewers);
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
        page.setList(rows.stream().map(r -> view(r, grants, owned, visits.get(r.getVisitId()))).toList());
        return ApiResponse.ok(page);
    }

    private static InterviewVO view(InterviewEntity row, List<Grant> grants, List<Long> owned,
            org.openats.modules.application.api.VisitAccess.Visit visit) {
        boolean current = visit != null && visit.current() && visit.schedule();
        boolean recordable = visit != null && visit.canRecordInterview();
        boolean mine = permitted(grants, row.getInterviewerAssignmentId(), row.getDepartmentId(), "INTERVIEW_RESULT");
        boolean attended = "PRESENT".equals(row.getAttendance());
        boolean evaluated = row.getEvaluatedAt() != null;
        boolean canAttend = "PENDING".equals(row.getAttendance()) && !row.getStartsAt().isAfter(Instant.now())
                && recorder(grants, owned, row) != null;
        return new InterviewVO(row.getInterviewId(), row.getParticipationId(), row.getApplicationId(),
                row.getOpeningId(), row.getInterviewerEmployeeId(), row.getCandidateName(), row.getOpeningTitle(),
                row.getInterviewerName(), row.getStartsAt(), row.getEndsAt(),
                row.getZoneId(), row.getLocalDate(), row.getLocation(), row.getAttendance(), row.getActualAt(),
                evaluated, mine ? row.getConclusion() : null, mine ? row.getEvaluatedAt() : null, row.getVersion(),
                recordable && canAttend, recordable && mine && attended && !evaluated, row.getVisitId(),
                visit == null ? null : visit.flowVersion(), current, visit != null && visit.issuedVisit());
    }

    @Transactional
    public ApiResponse<InterviewReceiptVO> schedule(ScheduleDTO input) {
        var subject = applications.lockForSchedule(input.getApplicationId());
        if (subject == null) return denied();
        boolean legacy = input.getFlowVersion() == null && input.getVisitId() == null;
        if (!legacy && (input.getFlowVersion() == null || input.getVisitId() == null))
            return invalid("请同时提交访问号与流程版本");
        Long company = subject.companyId();
        Long actor = subject.actorId();
        Long interviewer = input.getInterviewerEmployeeId();
        if (!recruiting.lockForWrite(company, subject.departmentId(), actor, interviewer)) return denied();
        var assigned = recruiting.grants(company, interviewer).stream()
                .filter(g -> g.permits(subject.departmentId(), "INTERVIEW_RESULT"))
                .map(Grant::id).max(Long::compareTo).orElse(null);
        if (assigned == null) return denied();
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
        var prior = mapper.receipt(key);
        if (prior != null && prior.getDigestVersion() == 1)
            return legacy ? replay(key, prior) : invalid("请求编号已用于其他内容");
        key = command(company, actor, subject.assignmentId(), "SCHEDULE", input.getRequestId(),
                2, key.getContentDigest(), input.getFlowVersion(), input.getVisitId());
        key.setDigestVersion(2);
        if (prior != null) return replay(key, prior);
        if (!input.getExpectedVersion().equals(subject.version()) || subject.visitId() == null
                || (legacy ? subject.flowVersion() != 1 || subject.version() != 2L
                        : !input.getFlowVersion().equals(subject.flowVersion()) || !input.getVisitId().equals(subject.visitId())))
            return invalid("请刷新应聘并确认当前面试访问");
        row.setVisitId(subject.visitId());
        row.setCompanyId(company);
        row.setApplicationId(input.getApplicationId());
        row.setOpeningId(subject.openingId());
        row.setDepartmentId(subject.departmentId());
        row.setLocation(input.getLocation().strip());
        row.setScheduledBy(actor);
        row.setSchedulerAssignmentId(subject.assignmentId());
        row.setInterviewerEmployeeId(interviewer);
        row.setInterviewerAssignmentId(assigned);
        if (mapper.schedule(row) != 1) return invalid("这条应聘已有面试安排");
        requireOne(mapper.participate(row));
        for (Instant start : options) mapper.addOption(row.getInterviewId(), start);
        return remember(key, row, 1L);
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
        if (subject == null || (!actor.equals(subject.getScheduledBy()) && !actor.equals(subject.getInterviewerEmployeeId()))) {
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
        if (attendance) {
            if ("INVITED".equals(row.getAttendance())) return invalid("候选人尚未确认面试时段");
            var owned = openings.scheduledOpenings(company, actor, List.of(row.getSchedulerAssignmentId()));
            assignment = recorder(grants, owned, row);
            if (assignment == null) return denied();
            boolean present = "PRESENT".equals(input.getAttendance());
            if (input.getConclusion() != null || input.getAttendance() == null || present != (input.getActualAt() != null)
                    || row.getStartsAt().isAfter(Instant.now()) || (present && input.getActualAt().isAfter(Instant.now()))) {
                return invalid("请核对出席状态和实际面试时间");
            }
        } else {
            assignment = row.getInterviewerAssignmentId();
            if (!actor.equals(row.getInterviewerEmployeeId())
                    || !permitted(grants, assignment, row.getDepartmentId(), "INTERVIEW_RESULT")) return denied();
            if (input.getAttendance() != null || input.getActualAt() != null || input.getConclusion() == null
                    || input.getConclusion().isBlank()) return invalid("请仅提交本人评价");
        }
        var key = command(company, actor, assignment, input.getOperation(), input.getRequestId(),
                input.getParticipationId(), input.getExpectedVersion(), input.getAttendance(),
                input.getActualAt(), input.getConclusion());
        var prior = mapper.receipt(key);
        if (prior != null) return replay(key, prior);
        var visit = applications.visits(company, List.of(row.getVisitId())).get(row.getVisitId());
        if (visit == null || !visit.canRecordInterview()) return invalid("原面试访问已结束");
        int changed = attendance ? mapper.attend(input, actor) : mapper.markEvaluated(input, actor);
        if (changed != 1) return invalid("参面状态或版本已变化，请刷新日程");
        if (!attendance) requireOne(mapper.evaluate(input, actor));
        return remember(key, row, input.getExpectedVersion() + 1);
    }

    private static Long recorder(List<Grant> grants, List<Long> owned, InterviewEntity row) {
        Long scheduler = row.getSchedulerAssignmentId();
        Long interviewer = row.getInterviewerAssignmentId();
        Long dept = row.getDepartmentId();
        if (owned.contains(row.getOpeningId()) && permitted(grants, scheduler, dept, "INTERVIEW_ATTENDANCE")
                && grants.stream().anyMatch(g -> scheduler.equals(g.id()) && g.actions().containsAll(SCHEDULER))) return scheduler;
        return permitted(grants, interviewer, dept, "INTERVIEW_ATTENDANCE") ? interviewer : null;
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
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            for (Object part : parts) {
                String text = part == null ? "" : part.toString();
                digest.update(((part == null ? -1 : text.length()) + ":" + text).getBytes(StandardCharsets.UTF_8));
            }
            key.setContentDigest(HexFormat.of().formatHex(digest.digest()));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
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
        if (!key.getContentDigest().equals(prior.getContentDigest())) return invalid("请求编号已用于其他内容");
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
