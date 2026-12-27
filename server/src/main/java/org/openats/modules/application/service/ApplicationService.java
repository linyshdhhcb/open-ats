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
public class ApplicationService {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private final ApplicationAccess openings;
    private final CandidateMaterials materials;
    private final ApplicationMapper mapper;

    @Transactional
    public ApiResponse<RegistrationVO> register(RegisterDTO input) {
        var scope = openings.applicationScope(input.getOpeningId(), true);
        if (scope == null) return denied();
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

        Long candidate = null;
        if (input.getReuseApplicationId() != null) {
            if (!scope.reuse()) return denied();
            var prior = mapper.detail(scope.companyId(), input.getOpeningId(), input.getReuseApplicationId());
            if (prior == null) return denied();
            candidate = prior.getCandidateId();
        }
        var receipt = mapper.receipt(key);
        if (receipt != null) {
            if (!scope.assignmentId().equals(receipt.getAssignmentId())) return denied();
            if (!key.getContentDigest().equals(receipt.getContentDigest())) return invalid("请求编号已用于其他内容");
            return ApiResponse.ok(new RegistrationVO(receipt.getApplicationId(), receipt.getVersion(), receipt.getStage()));
        }
        var saved = materials.append(scope.companyId(), scope.actorId(), candidate,
                new CandidateMaterials.Submission(input.getName().strip(), phone, email, input.getResumeText()));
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
        var scope = openings.applicationScope(opening, false);
        if (scope == null) return denied();
        int size = input.getPageSize();
        long total = mapper.count(scope.companyId(), opening);
        var rows = mapper.page(scope.companyId(), opening, (input.getPageNum() - 1L) * size, size);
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
        var scope = openings.applicationScope(opening, false);
        if (scope == null) return denied();
        var row = mapper.detail(scope.companyId(), opening, id);
        if (row == null) return denied();
        var material = materials.snapshots(scope.companyId(), List.of(row.getResumeId()), scope.contact());
        return ApiResponse.ok(view(row, material.get(row.getResumeId())));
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
}
