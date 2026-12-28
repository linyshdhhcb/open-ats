package org.openats.modules.opening.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.opening.dto.PublicationDTO;
import org.openats.modules.opening.mapper.OpeningMapper;
import org.openats.modules.opening.mapper.PublicationMapper;
import org.openats.modules.opening.vo.OpeningVO;
import org.openats.modules.opening.vo.PublicationVO;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PublicationService implements org.openats.modules.opening.api.PublicOpenings {
    @Override
    public java.util.List<Job> referralJobs(Long actor) {
        return publications.referralJobs(actor);
    }

    @Override
    public Long acceptingCompany(long publicationId) {
        return publications.acceptingCompany(publicationId);
    }

    @Override
    public Intake intake(long company, long publicationId, boolean lock) {
        var id = publications.openingFor(company, publicationId);
        if (id == null) return null;
        var row = openings.find(id, false);
        var owner = row.getOwnerEmployeeId();
        boolean assigned = lock && access.lockIntakeOwner(company, row.getDepartmentId(), owner);
        if (lock) {
            row = openings.find(id, true);
            if (!owner.equals(row.getOwnerEmployeeId())) return null;
        }
        var latest = publications.latest(publicationId);
        if (latest == null) return null;
        var grant = assigned ? access.activeAssignments(company, List.of(row.getOwnerAssignmentId()))
                .get(row.getOwnerAssignmentId()) : null;
        boolean valid = grant != null && !grant.manager() && grant.permits(row.getDepartmentId(), "APPLICATION_REGISTER")
                && grant.actions().contains("APPLICATION_READ");
        try {
            var content = JSON.readValue(latest.getContent(), PublicationDTO.Content.class);
            var form = new Form(latest.getPublicationId(), content.title(), content.category().name(),
                    content.requiredFields().stream().map(Enum::name).sorted().toList(), content.resumeOptional());
            return new Intake(id, row.getFlowRevisionId(), valid ? owner : null,
                    valid ? row.getOwnerAssignmentId() : null, form);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("发布版本无法读取", ex);
        }
    }

    private final OpeningMapper openings;
    private final PublicationMapper publications;
    private final OpeningAccess access;
    private final CurrentStaff identity;
    private static final ObjectMapper JSON = new ObjectMapper();

    public List<PublicationVO> visible(Long id) {
        return publications.visible(id);
    }

    private OpeningVO authorized(Long id, boolean lock) {
        var actor = identity.currentStaffId();
        var row = openings.find(id, false);
        if (actor == null || row == null || !identity.has("opening:stopIntake")) return null;
        var company = row.getCompanyId();
        var department = row.getDepartmentId();
        if (lock) {
            if (!access.lockForWrite(company, department, actor, actor)) return null;
            row = openings.find(id, true);
            if (row == null || !company.equals(row.getCompanyId()) || !department.equals(row.getDepartmentId())) return null;
        }
        var grants = access.grants(company, actor);
        if (OpeningService.authorized(row, grants, "OPENING_REVISE_JD") == null
                || OpeningService.authorized(row, grants, "OPENING_STOP_INTAKE") == null) return null;
        return row;
    }

    @Transactional(readOnly = true)
    public ApiResponse<PublicationVO> current(Long opening) {
        if (authorized(opening, false) == null) return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
        return ApiResponse.ok(publications.current(opening));
    }

    @Transactional
    public ApiResponse<Long> publish(PublicationDTO input) {
        var opening = authorized(input.openingId(), true);
        if (opening == null) return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
        if (!opening.getVersion().equals(input.expectedVersion()) || opening.isConfidential()
                || opening.getJdRevisionNo() == null || opening.getPeriodId() == null
                || !"ACCEPTING".equals(opening.getIntakeStatus()))
            return ApiResponse.userErrorParam("请确认职位已开放收件、非保密且已有 JD，刷新后重试");
        if (!input.endsAt().isAfter(input.startsAt()) || !input.endsAt().isAfter(Instant.now())
                || !input.content().validPay()) return ApiResponse.userErrorParam("请核对发布期限和薪资范围");
        var row = new PublicationVO();
        row.setStartsAt(input.startsAt());
        row.setEndsAt(input.endsAt());
        try {
            row.setContent(JSON.writeValueAsString(input.content()));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("无法保存发布内容", ex);
        }
        var actor = identity.currentStaffId();
        publications.withdraw(input.openingId(), actor);
        if (publications.publish(input.openingId(), actor, row) != 1 || publications.advanceVersion(input.openingId()) != 1)
            throw new IllegalStateException("发布失败");
        return ApiResponse.ok(row.getPublicationId());
    }

    @Transactional
    public ApiResponse<Void> withdraw(Long id, Long expectedVersion) {
        var opening = authorized(id, true);
        if (opening == null) return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
        if (!opening.getVersion().equals(expectedVersion) || publications.withdraw(id, identity.currentStaffId()) != 1)
            return ApiResponse.userErrorParam("发布已变化，请刷新");
        if (publications.advanceVersion(id) != 1) throw new IllegalStateException("下架失败");
        return ApiResponse.ok();
    }
}
