package org.openats.modules.opening.service;

import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.modules.opening.dto.*;
import org.openats.modules.opening.mapper.JdMapper;
import org.openats.modules.opening.mapper.OpeningMapper;
import org.openats.modules.opening.vo.*;
import org.openats.modules.recruiting.api.ConfigurationAccess;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class JdService {
    private final CurrentStaff identity;
    private final ConfigurationAccess config;
    private final OpeningAccess access;
    private final OpeningMapper openings;
    private final JdMapper mapper;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<PageResult<TemplateVO>> templatePage(TemplateQueryDTO input) {
        Long company = input.getCompanyId();
        Long actor = identity.currentStaffId();
        if (actor == null) return denied();
        if (input.getOpeningId() == null) {
            if (config.configurationGrant(company, "TEMPLATE_QUERY") == null) return denied();
            if (input.getDepartmentId() != null && !config.configurationDepartment(company, "TEMPLATE_QUERY",
                    input.getDepartmentId())) return denied();
        } else {
            // Job editors can select current templates only, never read the configuration archive.
            var row = openings.find(input.getOpeningId(), false);
            if (row == null || !company.equals(row.getCompanyId()) || input.getTemplateId() != null
                    || !identity.has("opening:reviseJD")
                    || OpeningService.authorized(row, access.grants(company, actor), "OPENING_REVISE_JD") == null
                    || input.getDepartmentId() != null && !input.getDepartmentId().equals(row.getDepartmentId())
                    || "DISABLED".equals(input.getStatus())) return denied();
            input.setDepartmentId(row.getDepartmentId());
            input.setStatus("ACTIVE");
        }
        long size = input.getPageSize();
        long total = mapper.count(input);
        var rows = mapper.page(input, (input.getPageNum() - 1L) * size);
        var page = new PageResult<TemplateVO>();
        page.setPageNum(input.getPageNum().longValue());
        page.setPageSize(size);
        page.setTotal(total);
        page.setPages((total + size - 1) / size);
        page.setList(rows);
        page.setEmptyFlag(rows.isEmpty());
        return ApiResponse.ok(page);
    }

    @Transactional
    public ApiResponse<TemplateReceiptVO> saveTemplate(SaveTemplateDTO input) {
        Long company = input.getCompanyId();
        Long actor = identity.currentStaffId();
        Long assignment = config.lockConfigurationGrant(company, "TEMPLATE_SAVE");
        if (assignment == null || actor == null) return denied();
        if ("DEPARTMENT".equals(input.getScope()) != (input.getDepartmentId() != null))
            return conflict("请选择与范围一致的部门");
        if (input.getDepartmentId() != null && !config.configurationDepartment(company, "TEMPLATE_SAVE",
                input.getDepartmentId())) return denied();
        Long template = input.getTemplateId();
        var key = OpeningService.command(company, actor, "SAVE_TEMPLATE", input.getRequestId(),
                template, input.getExpectedVersion(), input.getScope(), input.getDepartmentId(), input.getName(),
                input.getBodyFormat(), input.getResponsibilities(), input.getRequirements(), input.getStatus());
        key.setAssignmentId(assignment);
        var prior = mapper.prior(key);
        if (prior != null) {
            if (!assignment.equals(prior.createdAssignmentId())) return denied();
            if (!key.getContentDigest().equals(prior.contentDigest())) return conflict("请求编号已用于其他内容");
            return ApiResponse.ok(new TemplateReceiptVO(prior.templateId(), prior.revisionNo()));
        }
        if (template == null) {
            if (input.getExpectedVersion() != 0 || !"ACTIVE".equals(input.getStatus()))
                return conflict("请以初始版本创建启用的模板");
            template = mapper.nextTemplate();
        } else {
            var latest = mapper.latest(company, template);
            if (latest == null || !Objects.equals(input.getDepartmentId(), latest.departmentId())) return denied();
            if (!input.getExpectedVersion().equals(latest.revisionNo())) return conflict("模板已变化，请刷新后重试");
            if ("DISABLED".equals(latest.status())) return conflict("模板已停用");
            if ("DISABLED".equals(input.getStatus()) && (!latest.name().equals(input.getName())
                    || !latest.bodyFormat().equals(input.getBodyFormat())
                    || !latest.responsibilities().equals(input.getResponsibilities())
                    || !latest.requirements().equals(input.getRequirements())))
                return conflict("停用时不能同时修改模板内容");
        }
        int revision = Math.incrementExact(input.getExpectedVersion());
        if (mapper.save(input, key, template, revision) != 1) throw new IllegalStateException("模板写入失败");
        return ApiResponse.ok(new TemplateReceiptVO(template, revision));
    }

    @Transactional
    public ApiResponse<JdReceiptVO> reviseJD(ReviseJdDTO input) {
        Long actor = identity.currentStaffId();
        var initial = openings.find(input.getOpeningId(), false);
        if (actor == null || initial == null) return denied();
        Long company = initial.getCompanyId();
        Long department = initial.getDepartmentId();
        if (!access.lockForWrite(company, department, actor, actor)) return denied();
        var row = openings.find(input.getOpeningId(), true);
        if (row == null || !company.equals(row.getCompanyId()) || !department.equals(row.getDepartmentId()))
            return denied();
        var grant = OpeningService.authorized(row, access.grants(company, actor), "OPENING_REVISE_JD");
        if (grant == null) return denied();
        if (input.getTemplateId() != null && !identity.has("opening:templateQuery")) return denied();
        var key = OpeningService.command(company, actor, "REVISE_JD", input.getRequestId(),
                input.getOpeningId(), input.getExpectedVersion(), input.getTemplateId(), input.getTemplateRevisionNo(),
                input.getBodyFormat(), input.getResponsibilities(), input.getRequirements());
        var prior = openings.receipt(key);
        if (prior != null) {
            if (!grant.id().equals(prior.getAssignmentId())) return denied();
            if (!key.getContentDigest().equals(prior.getContentDigest())) return conflict("请求编号已用于其他内容");
            return ApiResponse.ok(new JdReceiptVO(row.getOpeningId(), prior.getVersion(),
                    Math.toIntExact(prior.getResultVersion())));
        }
        if (!row.getVersion().equals(input.getExpectedVersion()) || row.getPeriodId() == null)
            return conflict("职位已变化或未开放，请刷新后重试");
        if ((input.getTemplateId() == null) != (input.getTemplateRevisionNo() == null))
            return conflict("模板和修订号必须同时填写");
        if (input.getTemplateId() != null) {
            var source = mapper.latest(company, input.getTemplateId());
            if (source == null || source.departmentId() != null && !department.equals(source.departmentId()))
                return denied();
            if (!source.revisionNo().equals(input.getTemplateRevisionNo()) || !"ACTIVE".equals(source.status()))
                return conflict("模板已变更或停用，请重新选择");
        }
        int revision = row.getJdRevisionNo() == null ? 1 : Math.incrementExact(row.getJdRevisionNo());
        key.setAssignmentId(grant.id());
        key.setOpeningId(row.getOpeningId());
        key.setVersion(row.getVersion() + 1);
        key.setPeriodId(row.getPeriodId());
        key.setResultType("JD");
        key.setResultId(row.getOpeningId());
        key.setResultVersion((long) revision);
        if (mapper.publish(input, key) != 1 || mapper.point(key, row.getVersion()) != 1 || openings.remember(key) != 1)
            throw new IllegalStateException("职位说明修订写入不完整");
        return ApiResponse.ok(new JdReceiptVO(row.getOpeningId(), key.getVersion(), revision));
    }

    private static <T> ApiResponse<T> denied() {
        return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
    }

    private static <T> ApiResponse<T> conflict(String message) {
        return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR, message);
    }
}
