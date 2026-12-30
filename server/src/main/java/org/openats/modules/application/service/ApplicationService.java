package org.openats.modules.application.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HexFormat;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.modules.application.dto.RegisterDTO;
import org.openats.modules.application.api.InterviewAccess;
import org.openats.modules.application.api.VisitFacts;
import org.openats.modules.application.api.VisitAccess.Visit;
import org.openats.modules.application.dto.BoardQueryDTO;
import org.openats.modules.application.dto.AdvanceDTO;
import org.openats.modules.application.vo.BoardCardVO;
import org.openats.modules.application.vo.BoardFlowVO;
import org.openats.modules.application.dto.BoardFlowsDTO;
import org.openats.modules.application.mapper.FlowMapper;
import org.openats.modules.opening.api.ApplicationAccess.Operation;
import org.openats.modules.opening.api.ApplicationAccess.Scope;
import org.openats.modules.application.dto.ResumeQueryDTO;
import org.openats.modules.application.entity.ApplicationEntity;
import org.openats.modules.application.entity.RegistrationEntity;
import org.openats.modules.application.mapper.ApplicationMapper;
import org.openats.modules.application.vo.ApplicationVO;
import org.openats.modules.application.vo.RegistrationVO;
import org.openats.modules.candidate.api.CandidateMaterials;
import org.openats.modules.opening.api.ApplicationAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ApplicationService implements InterviewAccess, org.openats.modules.application.api.DraftAccess {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private final org.openats.common.model.CurrentStaff identity;
    private final ApplicationAccess openings;
    private final CandidateMaterials materials;
    private final ApplicationMapper mapper;
    private final org.openats.modules.application.mapper.PortalMapper portal;
    private final FlowMapper flows;
    private final org.openats.modules.application.mapper.ScreenMapper screens;
    private final org.openats.modules.application.mapper.IntakeMapper intake;
    private final VisitFacts facts;
    private final org.springframework.beans.factory.ObjectProvider<DynamicIntake> dynamic;

    boolean enabled(int version) {
        return version == 1 || dynamicEnabled();
    }

    private boolean dynamicEnabled() {
        return dynamic.stream().allMatch(DynamicIntake::enabled);
    }

    private org.openats.modules.application.entity.FlowEntity intakeFlow(Scope scope) {
        if (!scope.accepting() || scope.flowRevisionId() == null) return null;
        return publicFlow(scope.companyId(), scope.flowRevisionId());
    }

    @Override
    public java.util.Map<Long, Visit> visits(Long company, List<Long> ids) {
        if (ids.isEmpty()) return java.util.Map.of();
        boolean allowDynamic = dynamicEnabled();
        return mapper.visits(company, ids).stream()
                .map(v -> allowDynamic || v.flowVersion() == 1 ? v : new Visit(v.visitId(), v.flowVersion(),
                        v.currentVersion(), v.schedule(), false, v.issuedVisit(), v.withdrawalPending()))
                .collect(
                java.util.stream.Collectors.toMap(Visit::visitId, java.util.function.Function.identity()));
    }

    private Visit current(Scope scope, Long opening, Long id) {
        var row = mapper.lockCurrent(scope, opening, id);
        if (row == null || !enabled(row.getFlowVersion())) return null;
        return visits(scope.companyId(), List.of(row.getVisitId())).get(row.getVisitId());
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public InterviewSubject lockForSchedule(Long id) {
        Long opening = mapper.opening(id);
        var scope = openings.applicationScope(opening, Operation.SCHEDULE);
        if (scope == null || scope.restricted()) return null;
        var visit = current(scope, opening, id);
        return new InterviewSubject(scope.companyId(), opening, scope.departmentId(), scope.actorId(),
                scope.assignmentId(), visit != null && visit.schedule() ? visit.currentVersion() : null,
                visit == null ? null : visit.visitId(), visit == null ? null : visit.flowVersion());
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public Subject lockForDraft(Long id, Long seatId) {
        Long opening = mapper.opening(id);
        var scope = openings.applicationScope(opening, Operation.DRAFT);
        if (scope == null || scope.restricted() || !openings.lockSeat(scope.companyId(), opening, seatId)) return null;
        return draftSubject(scope, opening, id);
    }

    private Subject draftSubject(Scope scope, Long opening, Long id) {
        var visit = current(scope, opening, id);
        return new Subject(scope.companyId(), opening, scope.actorId(), scope.assignmentId(),
                visit != null && visit.draft() ? visit.currentVersion() : null,
                visit == null ? null : visit.visitId(), visit == null ? null : visit.flowVersion());
    }

    @Transactional
    public ApiResponse<java.util.Map<String, String>> upload(org.openats.modules.application.dto.ResumeUploadDTO input) {
        var scope = openings.applicationScope(input.getOpeningId(), Operation.REGISTER);
        if (scope == null || !scope.contact() || !identity.has("application:query")) return denied();
        if (intakeFlow(scope) == null) return invalid("职位当前未开放收件");
        return stagePdf(input, scope.companyId(), scope.assignmentId(), scope.actorId(), null);
    }

    ApiResponse<java.util.Map<String, String>> stagePdf(org.openats.modules.application.dto.ResumeUploadDTO input,
                                                         Long company, Long assignment, Long actor, Long accessId) {
        if (!input.getName().matches("(?i)[^/\\\\\\p{Cntrl}]+\\.pdf")) return invalid("请选择 PDF 简历");
        byte[] pdf;
        String extracted;
        try {
            pdf = java.util.Base64.getDecoder().decode(input.getPdf());
            if (pdf.length < 8 || pdf.length > 10485760 ||
                    !new String(pdf, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-")) return invalid("PDF 格式或大小不符");
            try (var doc = org.apache.pdfbox.Loader.loadPDF(pdf)) {
                if (doc.isEncrypted() || doc.getNumberOfPages() < 1 || doc.getNumberOfPages() > 100)
                    return invalid("仅支持未加密且不超过 100 页的 PDF");
                var text = new org.apache.pdfbox.text.PDFTextStripper();
                extracted = text.getText(doc).replace("\u0000", "").strip();
                if (extracted.length() > 100000) return invalid("简历文本过长");
            }
        } catch (java.io.IOException | IllegalArgumentException ex) {
            return invalid("无法读取 PDF，请检查文件或改用手录");
        }
        String id = java.util.UUID.randomUUID().toString();
        materials.stage(new CandidateMaterials.Upload(id, company, input.getOpeningId(), assignment,
                actor, input.getName(), pdf, extracted, accessId));
        return ApiResponse.ok(java.util.Map.of("assetId", id, "text", accessId == null && identity.has("application:preview") ? extracted : ""));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<String> original(Long id, boolean download) {
        if (!identity.has("application:query")) return denied();
        Long opening = mapper.opening(id);
        var scope = openings.applicationScope(opening, Operation.MATERIAL);
        if (scope == null || !scope.contact()) return denied();
        var row = mapper.detail(scope, opening, id);
        if (row == null) return denied();
        String data = materials.original(scope.companyId(), row.getResumeId(), download);
        return data == null ? denied() : ApiResponse.ok(data);
    }

    @Transactional
    public ApiResponse<RegistrationVO> register(RegisterDTO input) {
        var scope = openings.applicationScope(input.getOpeningId(), Operation.REGISTER);
        if (scope == null) return denied();
        return registerMaterial(input, scope, null);
    }

    // The candidate is resolved only from the locked case. Its event serves as the receipt.
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public ApiResponse<RegistrationVO> acceptTransfer(RegisterDTO input, Scope scope, Long candidate) {
        if (candidate == null || input.getReuseApplicationId() != null || scope.restricted()
                || !scope.actions().contains("APPLICATION_REGISTER") || !identity.has("application:register")) return denied();
        return registerMaterial(input, scope, candidate);
    }

    private ApiResponse<RegistrationVO> registerMaterial(RegisterDTO input, Scope scope, Long resolvedCandidate) {
        if (clean(input.getResumeText()) == null) {
            if (input.getAssetId() == null) return invalid("请上传简历或填写正文");
            input.setResumeText(null);
        }
        if (input.getAssetId() != null && (!scope.contact() || !identity.has("application:query"))) return denied();
        String phone = clean(input.getPhone());
        String email = clean(input.getEmail());
        if ((phone == null && email == null) || (phone != null && phone.chars().noneMatch(Character::isDigit))) {
            return invalid("请填写有效的联系方式");
        }
        if (!validDate(input)) return invalid("投递日期与时间精度不符或晚于当前时间");
        var key = new RegistrationEntity();
        key.setCompanyId(scope.companyId());
        key.setActorId(scope.actorId());
        key.setAssignmentId(scope.assignmentId());
        key.setRequestId(input.getRequestId());
        key.setContentDigest(digest(input.getOpeningId(), input.getName(), input.getPhone(), input.getEmail(),
                input.getResumeText(), input.getSourceCode(), input.getEvidenceRef(), input.getAppliedDate(),
                input.getPrecision(), input.getAppliedAt(), input.getReuseApplicationId()));

        if (input.getAssetId() != null || !"PLAIN".equals(input.getBodyFormat())) {
            key.setContentDigest(digest(key.getContentDigest(), input.getBodyFormat(), input.getAssetId()));
        }
        Long candidate = resolvedCandidate;
        if (input.getReuseApplicationId() != null) {
            if (!scope.reuse()) return denied();
            var prior = mapper.detail(scope, input.getOpeningId(), input.getReuseApplicationId());
            if (prior == null) return denied();
            candidate = prior.getCandidateId();
        }
        var receipt = resolvedCandidate == null ? mapper.receipt(key) : null;
        if (receipt != null) {
            if (!scope.assignmentId().equals(receipt.getAssignmentId())
                    || !input.getOpeningId().equals(mapper.opening(receipt.getApplicationId()))) return denied();
            if (!key.getContentDigest().equals(receipt.getContentDigest())) return invalid("请求编号已用于其他内容");
            return receipt(receipt);
        }
        var flow = intakeFlow(scope);
        if (flow == null) return invalid("职位当前未开放收件");
        key.setFlowVersion(flow.getFlowVersion());
        key.setStage(new BoardDefinition(flow).first());
        key.setVersion(1L);
        if (input.getAssetId() != null && !materials.available(input.getAssetId(), scope.companyId(),
                input.getOpeningId(), scope.assignmentId(), scope.actorId())) return invalid("原件已过期或不可用，请重新上传");
        return persist(input, key, candidate, resolvedCandidate == null);
    }

    org.openats.modules.application.entity.FlowEntity publicFlow(Long company, Long revision) {
        if (revision == null) return null;
        var flow = flows.detail(company, revision);
        return flow != null && "PUBLISHED".equals(flow.getStatus()) && enabled(flow.getFlowVersion()) ? flow : null;
    }

    ApiResponse<RegistrationVO> acceptTalent(Scope scope,
            org.openats.modules.application.mapper.TalentMapper.Member member,
            org.openats.modules.application.mapper.TalentMapper.Invite invite) {
        var flow = intakeFlow(scope);
        if (flow == null) return invalid("职位当前未开放收件");
        var snapshot = materials.snapshots(scope.companyId(), List.of(member.resume()), true).get(member.resume());
        if (snapshot == null || snapshot.resumeText() == null && !snapshot.attached())
            return invalid("请先补充简历");
        var input = new RegisterDTO();
        input.setOpeningId(invite.opening());
        input.setName(snapshot.name());
        input.setEmail(member.email());
        input.setPhone(snapshot.phone());
        input.setSourceCode(member.source());
        input.setEvidenceRef(invite.evidence());
        input.setAppliedDate(invite.verifiedAt().atZone(BUSINESS_ZONE).toLocalDate());
        input.setPrecision("INSTANT");
        input.setAppliedAt(invite.verifiedAt());
        input.setResumeText(snapshot.resumeText());
        input.setBodyFormat(snapshot.format());
        if (snapshot.attached()) input.setAssetId(materials.copyOriginal(scope.companyId(),member.resume(),
                invite.opening(),scope.assignmentId(),scope.actorId()));
        var key = new RegistrationEntity();
        key.setCompanyId(scope.companyId());
        key.setAssignmentId(scope.assignmentId());
        key.setActorId(scope.actorId());
        key.setFlowVersion(flow.getFlowVersion());
        key.setStage(new BoardDefinition(flow).first());
        key.setVersion(1L);
        return persist(input,key,member.candidate(),false);
    }

    ApiResponse<RegistrationVO> persist(RegisterDTO input, RegistrationEntity key, Long candidate, boolean staffReceipt) {
        var saved = materials.append(key.getCompanyId(), key.getActorId(), candidate,
                new CandidateMaterials.Submission(input.getName().strip(), clean(input.getPhone()), clean(input.getEmail()),
                        clean(input.getResumeText()), input.getBodyFormat(), input.getAssetId(), key.getPortalAccessId()));
        if (saved == null) return denied();
        if (mapper.register(input, key, saved.candidateId(), saved.resumeId()) != 1)
            throw new IllegalStateException("应聘记录不完整");
        key.setResultVisitId(mapper.startVisit(key));
        if (key.getResultVisitId() == null || staffReceipt && mapper.remember(key) != 1)
            throw new IllegalStateException("应聘首访或回执写入失败");
        return receipt(key);
    }

    static ApiResponse<RegistrationVO> receipt(RegistrationEntity row) {
        if (row.getFlowVersion() == null) return invalid("原访问记录不完整，请核实");
        return ApiResponse.ok(new RegistrationVO(row.getApplicationId(), row.getVersion(), row.getStage(),
                row.getFlowVersion(), row.getResultVisitId(),
                "WITHDRAW".equals(row.getCommand()) && row.getResultVisitId() != null, row.getPauseId()));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<PageResult<ApplicationVO>> resumes(ResumeQueryDTO input) {
        Long opening = input.getOpeningId();
        var scope = openings.applicationScope(opening, Operation.MATERIAL);
        if (!visible(scope, opening)) return denied();
        int size = input.getPageSize();
        long total = mapper.count(scope, opening, null);
        var rows = mapper.page(scope, opening, null, (input.getPageNum() - 1L) * size, size);
        var snapshots = materials.snapshots(scope.companyId(),
                rows.stream().map(ApplicationEntity::getResumeId).toList(), false);
        var result = new PageResult<ApplicationVO>();
        result.setPageNum(input.getPageNum().longValue());
        result.setPageSize((long) size);
        result.setPages((total + size - 1) / size);
        result.setTotal(total);
        result.setEmptyFlag(rows.isEmpty());
        result.setList(rows.stream().map(r -> view(r, snapshots.get(r.getResumeId()), scope)).toList());
        return ApiResponse.ok(result);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<ApplicationVO> detail(Long id) {
        Long opening = mapper.opening(id);
        var scope = openings.applicationScope(opening, Operation.MATERIAL);
        if (scope == null) return denied();
        var row = mapper.detail(scope, opening, id);
        if (row == null) return denied();
        var material = materials.snapshots(scope.companyId(), List.of(row.getResumeId()), scope.contact());
        var result = view(row, material.get(row.getResumeId()), scope);
        if (scope.contact()) {
            if ("CAREERS".equals(row.getEntryMode())) result.setFormSnapshot(intake.snapshot(scope.companyId(), id));
            String contact = portal.contact(id);
            if (contact != null) {
                result.setEmail(contact);
                String status = portal.reviewStatus(id);
                result.setPortalReview("REVIEW_REQUEST".equals(status) || "DELIVERY_FAILED".equals(status));
            }
        }
        result.setHistory(mapper.history(scope, id));
        var pauses = mapper.pauses(scope, id).stream().collect(java.util.stream.Collectors.groupingBy(
                org.openats.modules.application.vo.PauseVO::getVisitId));
        for (var visit : result.getHistory()) {
            visit.setPauses(pauses.getOrDefault(visit.getVisitId(), List.of()));
            for (var pause : visit.getPauses()) {
                boolean allowed = !scope.restricted() && switch (java.util.Objects.toString(pause.getEndKind(), "")) {
                    case "RESUME" -> scope.actions().contains("APPLICATION_RESUME") && identity.has("application:resume");
                    case "WITHDRAW" -> scope.actions().contains("APPLICATION_WITHDRAW") && identity.has("application:withdraw");
                    case "CORRECT" -> scope.actions().contains("APPLICATION_CORRECT") && identity.has("application:correct");
                    default -> false;
                };
                if (!allowed) {
                    pause.setEndedBy(null);
                    pause.setEndRecordedAt(null);
                }
            }
            var window = new PauseIntervals.Range(visit.getEnteredAt(), visit.getObservedUntil());
            long stopped = PauseIntervals.union(window, visit.getPauses().stream()
                    .map(p -> new PauseIntervals.Range(p.getStartedAt(), p.getEndedAt())).toList()).getSeconds();
            visit.setPausedSeconds(stopped);
            visit.setNetSeconds(Math.max(0L, visit.getDurationSeconds() - stopped));
        }
        result.setTerminalAt(row.getTerminalAt());
        result.setTerminalRecordedAt(row.getTerminalRecordedAt());
        if (scope.contact()) result.setTerminalReasonCode(row.getTerminalReasonCode());
        if (scope.contact() && result.getHistory().stream().anyMatch(v -> v.getReasonCode() != null)) {
            var revisions = new java.util.HashMap<Integer,BoardDefinition>();
            result.getHistory().stream().filter(v -> v.getReasonCode() != null)
                    .forEach(v -> v.setReasonLabel("WITHDRAW".equals(v.getExitAction()) ? "本人撤回" :
                        revisions.computeIfAbsent(v.getFlowVersion(),version ->
                            new BoardDefinition(flows.byVersion(scope.companyId(),version))).reasonLabel(v.getReasonCode())));
        }
        return ApiResponse.ok(result);
    }

    private boolean visible(Scope scope, Long opening) {
        // Distinguish an empty column from a guessed opening without any reader grant.
        return scope != null && (!scope.restricted() || mapper.count(scope, opening, null) > 0);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<List<BoardFlowVO>> boardFlows(BoardFlowsDTO input) {
        Long opening = input.getOpeningId();
        Scope scope = openings.applicationScope(opening, Operation.BOARD);
        if (!visible(scope, opening)) return denied();
        return ApiResponse.ok(mapper.boardFlows(scope, opening).stream()
                .map(BoardDefinition::new).map(BoardDefinition::view).toList());
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<PageResult<BoardCardVO>> queryPage(BoardQueryDTO input) {
        Long opening = input.getOpeningId();
        var scope = openings.applicationScope(opening, Operation.BOARD);
        if (!visible(scope, opening)) return denied();
        if ((input.getStage() == null) == (input.getCapability() == null))
            return invalid("请按阶段或办理能力选择一种筛选方式");
        if ("SCHEDULE".equals(input.getCapability()) && (!scope.schedule() || !identity.has("interview:schedule"))
                || "DRAFT".equals(input.getCapability()) && (!scope.draft() || !identity.has("offer:create"))) return denied();
        if (input.getStage() != null && input.getFlowVersion() == null) input.setFlowVersion(1);
        int size = input.getPageSize();
        boolean allowDynamic = dynamicEnabled();
        long total = mapper.boardCount(scope, opening, input, allowDynamic);
        var rows = mapper.boardPage(scope, opening, input, allowDynamic, (input.getPageNum() - 1L) * size);
        BoardDefinition definition = null;
        if (input.getStage() != null && !rows.isEmpty() && !scope.restricted()
                && enabled(input.getFlowVersion())) {
            definition = new BoardDefinition(flows.byVersion(scope.companyId(), input.getFlowVersion()));
        }
        var active = definition;
        boolean readCases = scope.actions().contains("APPLICATION_CASE_READ") && identity.has("application:caseRead");
        boolean createCases = readCases && scope.actions().contains("APPLICATION_CASE_CREATE") && identity.has("application:caseCreate");
        boolean allowAdvance = scope.advance() && identity.has("application:advance");
        boolean allowPause = scope.actions().contains("APPLICATION_PAUSE") && identity.has("application:pause");
        boolean allowResume = scope.actions().contains("APPLICATION_RESUME") && identity.has("application:resume");
        boolean allowReturn = scope.actions().contains("APPLICATION_RETURN_STAGE") && identity.has("application:returnStage");
        boolean allowEliminate = scope.actions().contains("APPLICATION_ELIMINATE") && identity.has("application:eliminate");
        boolean allowWithdraw = scope.actions().contains("APPLICATION_WITHDRAW") && identity.has("application:withdraw");
        boolean allowReactivate = scope.actions().contains("APPLICATION_REACTIVATE") && identity.has("application:reactivate");
        var interviews = facts.interviews(scope.companyId(), rows.stream().map(ApplicationEntity::getVisitId)
                .filter(java.util.Objects::nonNull).toList());
        var snapshots = materials.snapshots(scope.companyId(),
                rows.stream().map(ApplicationEntity::getResumeId).toList(), false);
        var prior = rows.stream().filter(ApplicationEntity::isClosedPeriod).toList();
        var continued = openings.assigned(scope, opening, "APPLICATION", prior.stream()
                .map(ApplicationEntity::getApplicationId).toList());
        var continuedPauses = openings.assigned(scope, opening, "PAUSE", prior.stream()
                .map(ApplicationEntity::getPauseId).filter(java.util.Objects::nonNull).toList());
        var result = new PageResult<BoardCardVO>();
        result.setPageNum(input.getPageNum().longValue());
        result.setPageSize((long) size);
        result.setPages((total + size - 1) / size);
        result.setTotal(total);
        result.setEmptyFlag(rows.isEmpty());
        result.setList(rows.stream().map(row -> {
            boolean paused = row.getPauseId() != null;
            boolean assigned = !row.isClosedPeriod() || continued.contains(row.getApplicationId())
                    && (!paused || continuedPauses.contains(row.getPauseId()));
            boolean reassign = PauseService.needsReassignment(scope, row) || paused && !assigned && !scope.restricted();
            boolean eligible = !row.isClosedPeriod() && !paused && allowAdvance && active != null && row.getVisitId() != null;
            List<BoardFlowVO.Target> targets = eligible ? active.targets(row.getStage(), interviews, row.getVisitId()) : List.of();
            List<BoardFlowVO.Target> waiverTargets = eligible ? active.waiverTargets(row.getStage(), interviews, row.getVisitId()) : List.of();
            var actions = new java.util.ArrayList<String>();
            if (active != null) {
                if (readCases) actions.add("APPLICATION_CASE_READ");
                if (createCases && !row.isClosedPeriod() && !row.isCorrected()) actions.add("APPLICATION_CASE_CREATE");
                if (assigned && allowWithdraw && row.getVisitId() != null && !row.isWithdrawalPending()) actions.add("APPLICATION_WITHDRAW");
                if (!paused && !row.isClosedPeriod() && allowPause && active.ordinary(row.getStage())) actions.add("APPLICATION_PAUSE");
                if (paused && allowResume && !reassign) actions.add("APPLICATION_RESUME");
                if (!paused && !row.isClosedPeriod() && allowReturn && active.hasReturn(row.getStage())) actions.add("APPLICATION_RETURN_STAGE");
                if (assigned && !paused && allowEliminate && active.ordinary(row.getStage())) actions.add("APPLICATION_ELIMINATE");
                if (!row.isClosedPeriod() && allowReactivate && row.getTerminalVisitId() != null) actions.add("APPLICATION_REACTIVATE");
            }
            return new BoardCardVO(row.getApplicationId(), opening, snapshots.get(row.getResumeId()).name(),
                    row.getStage(), row.getVersion(), row.getAppliedDate(), row.getEnteredAt(), !targets.isEmpty(),
                    row.getFlowVersion(), row.getVisitId(),
                    row.isCorrected() && !"CORRECTED".equals(row.getStage()) ? row.getStageLabel() + "（已更正）" : row.getStageLabel(), targets,
                    List.copyOf(actions), scope.restricted() ? null : row.getTerminalVisitId(),
                    !scope.restricted() && row.isWithdrawalPending(), paused,
                    scope.restricted() ? null : row.getPauseId(), row.getReviewDate(), reassign, row.isClosedPeriod(),
                    waiverTargets, waiverTargets.isEmpty() ? List.of() : interviews.waivable().get(row.getVisitId()));
        }).toList());
        return ApiResponse.ok(result);
    }

    @Transactional
    public ApiResponse<RegistrationVO> advance(AdvanceDTO input) {
        return move(input, false);
    }

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public ApiResponse<RegistrationVO> move(AdvanceDTO input, boolean returning) {
        Long opening = mapper.opening(input.getApplicationId());
        var scope = openings.applicationScope(opening, returning ? Operation.RETURN : Operation.ADVANCE);
        if (scope == null || scope.restricted() || returning && !identity.has("application:board")) return denied();
        List<VisitFacts.ReviewWaiver> waivers = input.getReviewWaivers() == null ? List.of() : input.getReviewWaivers();
        if (!waivers.isEmpty() && (returning || !identity.has("application:advance") || !scope.advance())) return denied();
        if (!waivers.isEmpty() && (input.getFlowVersion() == null || input.getVisitId() == null))
            return invalid("请核对缺评对应的阶段访问");
        if (returning && (input.getVisitId() == null || input.getFlowVersion() == null || input.getReasonCode() == null))
            return invalid("请核对退回访问、版本和原因");
        boolean legacy = input.getFlowVersion() == null && input.getVisitId() == null && input.getReasonCode() == null;
        if (!legacy && (input.getVisitId() == null || input.getFlowVersion() == null))
            return invalid("请同时提交访问号和流程版本");
        var key = new RegistrationEntity();
        key.setCompanyId(scope.companyId());
        key.setActorId(scope.actorId());
        key.setAssignmentId(scope.assignmentId());
        key.setApplicationId(input.getApplicationId());
        key.setRequestId(input.getRequestId());
        var prior = mapper.advanceReceipt(key);
        String legacyDigest = digest(input.getApplicationId(), input.getTargetStage(),
                input.getExpectedVersion(), input.getReason());
        key.setDigestVersion(2);
        key.setCommand(returning ? "RETURN" : "ADVANCE");
        key.setContentDigest(digest(2, key.getCommand(), legacyDigest, input.getFlowVersion(), input.getVisitId(), input.getReasonCode()));
        if (!waivers.isEmpty()) {
            var itemDigests = waivers.stream().map(w -> digest(w.participationId(), w.version(), w.reason())).sorted().toList();
            key.setContentDigest(digest(key.getContentDigest(), "REVIEW_WAIVERS", String.join("", itemDigests)));
        }
        if (prior != null) {
            if (prior.getApplicationId() == null) return invalid("请求编号已用于其他内容");
            if (!scope.assignmentId().equals(prior.getAssignmentId())) return denied();
            if (!key.getCommand().equals(prior.getCommand())) return invalid("请求编号已用于其他内容");
            boolean matches = prior.getDigestVersion() == 1 ? legacy && legacyDigest.equals(prior.getContentDigest())
                    : key.getContentDigest().equals(prior.getContentDigest());
            if (!matches) return invalid("请求编号已用于其他内容");
            return receipt(prior);
        }
        var current = mapper.lockCurrent(scope, opening, input.getApplicationId());
        if (current == null || !input.getExpectedVersion().equals(current.getVersion()) || !enabled(current.getFlowVersion()))
            return invalid("应聘阶段或版本已变化，请刷新看板");
        if (legacy) {
            if (current.getFlowVersion() != 1 || current.getVersion() != 1L || !"SCREENING".equals(current.getStage())
                    || !"INTERVIEW".equals(input.getTargetStage())) return invalid("请刷新后按当前访问办理");
        } else if (!input.getVisitId().equals(current.getVisitId()) || !input.getFlowVersion().equals(current.getFlowVersion()))
            return invalid("当前访问或流程版本已变化");
        var definition = new BoardDefinition(flows.byVersion(scope.companyId(), current.getFlowVersion()));
        var interviews = facts.interviews(scope.companyId(), List.of(current.getVisitId()));
        List<BoardFlowVO.Target> targets;
        if (!waivers.isEmpty()) {
            var required = interviews.waivable().getOrDefault(current.getVisitId(), List.of());
            if (!matchesMissingReviews(required, waivers)) return invalid("缺评记录已变化或不可豁免，请刷新看板");
            targets = definition.waiverTargets(current.getStage(), interviews, current.getVisitId());
        } else {
            targets = returning ? definition.returns(current.getStage(), interviews, current.getVisitId())
                    : definition.targets(current.getStage(), interviews, current.getVisitId());
        }
        if (!returning && definition.screening(current.getStage())
                && screens.blocked(current.getVisitId(),input.getApplicationId()))
            return invalid("请先完成当前材料的筛选复核并确认通过");
        var edge = targets.stream()
                .filter(t -> t.targetStage().equals(input.getTargetStage())).findFirst().orElse(null);
        if (edge == null) return invalid("当前访问不允许此推进路径");
        if (input.getReasonCode() == null) {
            if (edge.reasonRequired()) return invalid("请选择推进原因");
        } else {
            var option = edge.reasons().stream().filter(r -> r.code().equals(input.getReasonCode())).findFirst().orElse(null);
            if (option == null || option.needsNote() && clean(input.getReason()) == null) return invalid("请核对推进原因和说明");
        }
        key.setSourceStage(current.getStage());
        key.setSourceVisitId(current.getVisitId());
        key.setFlowVersion(current.getFlowVersion());
        key.setStage(input.getTargetStage());
        key.setReasonCode(input.getReasonCode());
        key.setExitReason(input.getReason());
        key.setVersion(current.getVersion() + 1);
        if (mapper.advance(key, input.getExpectedVersion(), opening) != 1) return invalid("应聘阶段或版本已变化，请刷新看板");
        if (mapper.finishSource(key) != 1) throw new IllegalStateException("阶段访问已变化");
        key.setResultVisitId(mapper.startTarget(key, input.getReason()));
        if (key.getResultVisitId() == null || mapper.rememberAdvance(key) != 1)
            throw new IllegalStateException("阶段访问或回执写入不完整");
        if (!waivers.isEmpty()) facts.recordWaivers(scope.companyId(), scope.actorId(), input.getRequestId(), current.getVisitId(), waivers);
        return receipt(key);
    }

    private static boolean matchesMissingReviews(List<VisitFacts.MissingReview> missing, List<VisitFacts.ReviewWaiver> waivers) {
        if (missing.size() != waivers.size()) return false;
        var versions = new java.util.HashMap<Long,Long>();
        missing.forEach(item -> versions.put(item.participationId(), item.version()));
        return waivers.stream().allMatch(item -> item.version().equals(versions.remove(item.participationId())));
    }

    private static ApplicationVO view(ApplicationEntity row, CandidateMaterials.Snapshot snapshot, Scope scope) {
        var result = new ApplicationVO();
        result.setPauseId(scope.restricted() ? null : row.getPauseId());
        result.setReviewDate(row.getReviewDate());
        result.setPaused(row.getPauseId() != null);
        result.setNeedsReassignment(PauseService.needsReassignment(scope, row));
        result.setWithdrawalPending(!scope.restricted() && row.isWithdrawalPending());
        result.setApplicationId(row.getApplicationId());
        result.setOpeningId(row.getOpeningId());
        result.setName(snapshot.name());
        result.setResumeVersion(snapshot.resumeVersion());
        result.setPhone(snapshot.phone());
        result.setEmail(snapshot.email());
        result.setResumeText(snapshot.resumeText());
        result.setBodyFormat(snapshot.format());
        result.setAttached(snapshot.attached());
        result.setSourceCode(row.getSourceCode());
        result.setSourceName(row.getSourceName());
        result.setAppliedDate(row.getAppliedDate());
        result.setPrecision(row.getPrecision());
        result.setAppliedAt(row.getAppliedAt());
        result.setAcceptedAt(row.getAcceptedAt());
        result.setCreatedAt(row.getCreatedAt());
        result.setEntryMode(row.getEntryMode());
        result.setStage(row.getStage());
        result.setFlowVersion(row.getFlowVersion());
        result.setVisitId(row.getVisitId());
        result.setStageLabel(row.getStageLabel());
        result.setVersion(row.getVersion());
        return result;
    }

    private static boolean validDate(RegisterDTO input) {
        LocalDate date = input.getAppliedDate();
        Instant time = input.getAppliedAt();
        if (date.getYear() < 1 || date.isAfter(LocalDate.now(BUSINESS_ZONE))) return false;
        if ("DATE".equals(input.getPrecision())) return time == null;
        return time != null && !time.isAfter(Instant.now()) && !time.isBefore(date.atStartOfDay(BUSINESS_ZONE).toInstant())
                && time.isBefore(date.plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant());
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    static String digest(Object... parts) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            for (Object part : parts) {
                String text = part == null ? "" : part.toString();
                digest.update(((part == null ? -1 : text.length()) + ":" + text).getBytes(StandardCharsets.UTF_8));
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static <T> ApiResponse<T> denied() {
        return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
    }

    private static <T> ApiResponse<T> invalid(String message) {
        return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR, message);
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public boolean lockForDisposition(Long company, Long applicationId) {
        return mapper.lockApplication(company, applicationId) != null;
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public boolean withdrawalPending(Long company, Long application) {
        return !Boolean.FALSE.equals(mapper.withdrawalPending(company, application));
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public Subject lockForIssue(Long id, Long seatId) {
        Long opening = mapper.opening(id);
        var scope = openings.applicationScope(opening, Operation.ISSUE);
        if (scope == null || scope.restricted() || !openings.lockSeat(scope.companyId(), opening, seatId)) return null;
        return draftSubject(scope, opening, id);
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void waitForResponse(Subject subject, Long id, java.time.Instant issuedAt) {
        if (mapper.waitForResponse(subject, id) != 1 || mapper.finishInterview(subject, id, issuedAt) != 1
                || mapper.startResponse(subject, id, issuedAt) != 1) {
            throw new IllegalStateException("应聘阶段流转失败");
        }
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void transition(Transition change) {
        boolean pending = "PENDING_ARRIVAL".equals(change.after());
        boolean valid = "OFFER_CLOSED".equals(change.after()) && java.util.Set.of("WAIT_RESPONSE","PENDING_ARRIVAL").contains(change.before())
                || "WAIT_RESPONSE".equals(change.before()) && (pending || "REJECTED".equals(change.after()))
                || "PENDING_ARRIVAL".equals(change.before()) && "ARRIVED".equals(change.after());
        if (!valid || mapper.transition(change) != 1 || mapper.exitVisit(change) != 1
                || (pending && mapper.enterVisit(change) != 1)) {
            throw new IllegalStateException("录用阶段与应聘记录不一致");
        }
        if ("OFFER_CLOSED".equals(change.after())) mapper.closePortal(change);
    }
}
