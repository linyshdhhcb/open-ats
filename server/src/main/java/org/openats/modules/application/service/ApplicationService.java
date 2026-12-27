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
import org.openats.modules.application.dto.BoardQueryDTO;
import org.openats.modules.application.dto.AdvanceDTO;
import org.openats.modules.application.vo.BoardCardVO;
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

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public InterviewSubject lockForSchedule(Long id) {
        Long opening = mapper.opening(id);
        var scope = openings.applicationScope(opening, Operation.SCHEDULE);
        if (scope == null || scope.restricted()) return null;
        Long version = mapper.interviewVersion(scope.companyId(), opening, id);
        return new InterviewSubject(scope.companyId(), opening, scope.departmentId(), scope.actorId(),
                scope.assignmentId(), version);
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public Subject lockForDraft(Long id) {
        Long opening = mapper.opening(id);
        var scope = openings.applicationScope(opening, Operation.DRAFT);
        if (scope == null || scope.restricted()) return null;
        return new Subject(scope.companyId(), opening, scope.actorId(), scope.assignmentId(),
                mapper.interviewVersion(scope.companyId(), opening, id));
    }

    @Transactional
    public ApiResponse<java.util.Map<String, String>> upload(org.openats.modules.application.dto.ResumeUploadDTO input) {
        var scope = openings.applicationScope(input.getOpeningId(), Operation.REGISTER);
        if (scope == null || !scope.contact() || !identity.has("application:query")) return denied();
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
        materials.stage(new CandidateMaterials.Upload(id, scope.companyId(), input.getOpeningId(), scope.assignmentId(),
                scope.actorId(), input.getName(), pdf, extracted));
        return ApiResponse.ok(java.util.Map.of("assetId", id, "text", identity.has("application:preview") ? extracted : ""));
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
        Long candidate = null;
        if (input.getReuseApplicationId() != null) {
            if (!scope.reuse()) return denied();
            var prior = mapper.detail(scope, input.getOpeningId(), input.getReuseApplicationId());
            if (prior == null) return denied();
            candidate = prior.getCandidateId();
        }
        var receipt = mapper.receipt(key);
        if (receipt != null) {
            if (!scope.assignmentId().equals(receipt.getAssignmentId())) return denied();
            if (!key.getContentDigest().equals(receipt.getContentDigest())) return invalid("请求编号已用于其他内容");
            return ApiResponse.ok(new RegistrationVO(receipt.getApplicationId(), receipt.getVersion(), receipt.getStage()));
        }
        if (input.getAssetId() != null && !materials.available(input.getAssetId(), scope.companyId(),
                input.getOpeningId(), scope.assignmentId(), scope.actorId())) return invalid("原件已过期或不可用，请重新上传");
        var saved = materials.append(scope.companyId(), scope.actorId(), candidate,
                new CandidateMaterials.Submission(input.getName().strip(), phone, email, input.getResumeText(), input.getBodyFormat(), input.getAssetId()));
        if (saved == null) return denied();
        if (mapper.register(input, key, saved.candidateId(), saved.resumeId()) != 1
                || mapper.startVisit(key) != 1 || mapper.remember(key) != 1) {
            throw new IllegalStateException("应聘记录不完整");
        }
        return ApiResponse.ok(new RegistrationVO(key.getApplicationId(), 1L, "SCREENING"));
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
        result.setList(rows.stream().map(r -> view(r, snapshots.get(r.getResumeId()))).toList());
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
        var result = view(row, material.get(row.getResumeId()));
        result.setHistory(mapper.history(scope, id));
        return ApiResponse.ok(result);
    }

    private boolean visible(Scope scope, Long opening) {
        // Distinguish an empty column from a guessed opening without any reader grant.
        return scope != null && (!scope.restricted() || mapper.count(scope, opening, null) > 0);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<PageResult<BoardCardVO>> queryPage(BoardQueryDTO input) {
        Long opening = input.getOpeningId();
        var scope = openings.applicationScope(opening, Operation.BOARD);
        if (!visible(scope, opening)) return denied();
        int size = input.getPageSize();
        long total = mapper.count(scope, opening, input.getStage());
        var rows = mapper.page(scope, opening, input.getStage(), (input.getPageNum() - 1L) * size, size);
        var snapshots = materials.snapshots(scope.companyId(),
                rows.stream().map(ApplicationEntity::getResumeId).toList(), false);
        var result = new PageResult<BoardCardVO>();
        result.setPageNum(input.getPageNum().longValue());
        result.setPageSize((long) size);
        result.setPages((total + size - 1) / size);
        result.setTotal(total);
        result.setEmptyFlag(rows.isEmpty());
        result.setList(rows.stream().map(row -> new BoardCardVO(row.getApplicationId(), opening,
                snapshots.get(row.getResumeId()).name(), row.getStage(), row.getVersion(), row.getAppliedDate(),
                row.getEnteredAt(), scope.advance() && "SCREENING".equals(row.getStage()))).toList());
        return ApiResponse.ok(result);
    }

    @Transactional
    public ApiResponse<RegistrationVO> advance(AdvanceDTO input) {
        Long opening = mapper.opening(input.getApplicationId());
        // Lock company and opening in the same order as reassignment. Recheck the actor even on retries.
        var scope = openings.applicationScope(opening, Operation.ADVANCE);
        if (scope == null || !scope.advance() || scope.restricted()) return denied();
        if (!"INTERVIEW".equals(input.getTargetStage())) return invalid("只可从初筛推进到面试");
        var key = new RegistrationEntity();
        key.setCompanyId(scope.companyId());
        key.setActorId(scope.actorId());
        key.setAssignmentId(scope.assignmentId());
        key.setApplicationId(input.getApplicationId());
        key.setRequestId(input.getRequestId());
        key.setContentDigest(digest(input.getApplicationId(), input.getTargetStage(),
                input.getExpectedVersion(), input.getReason()));
        var prior = mapper.advanceReceipt(key);
        if (prior != null) {
            if (!scope.assignmentId().equals(prior.getAssignmentId())) return denied();
            if (!key.getContentDigest().equals(prior.getContentDigest())) return invalid("请求编号已用于其他内容");
            return ApiResponse.ok(new RegistrationVO(prior.getApplicationId(), prior.getVersion(), prior.getStage()));
        }
        if (mapper.advance(key, input.getExpectedVersion(), opening) != 1) {
            return invalid("应聘阶段或版本已变化，请刷新看板");
        }
        if (mapper.finishScreening(key) != 1 || mapper.startInterview(key, input.getReason()) != 1
                || mapper.rememberAdvance(key) != 1) {
            throw new IllegalStateException("阶段访问或回执写入不完整");
        }
        return ApiResponse.ok(new RegistrationVO(key.getApplicationId(), input.getExpectedVersion() + 1, "INTERVIEW"));
    }

    private static ApplicationVO view(ApplicationEntity row, CandidateMaterials.Snapshot snapshot) {
        var result = new ApplicationVO();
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

    private static String digest(Object... parts) {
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
    public Subject lockForIssue(Long id) {
        Long opening = mapper.opening(id);
        var scope = openings.applicationScope(opening, Operation.ISSUE);
        if (scope == null || scope.restricted()) return null;
        return new Subject(scope.companyId(), opening, scope.actorId(), scope.assignmentId(),
                mapper.interviewVersion(scope.companyId(), opening, id));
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
        boolean valid = "WAIT_RESPONSE".equals(change.before()) && (pending || "REJECTED".equals(change.after()))
                || "PENDING_ARRIVAL".equals(change.before()) && "ARRIVED".equals(change.after());
        if (!valid || mapper.transition(change) != 1 || mapper.exitVisit(change) != 1
                || (pending && mapper.enterVisit(change) != 1)) {
            throw new IllegalStateException("录用阶段与应聘记录不一致");
        }
    }
}
