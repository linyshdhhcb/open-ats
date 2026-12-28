package org.openats.modules.application.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.modules.application.dto.*;
import org.openats.modules.application.entity.FlowCommandEntity;
import org.openats.modules.application.entity.FlowEntity;
import org.openats.modules.application.mapper.FlowMapper;
import org.openats.modules.application.vo.*;
import org.openats.modules.opening.api.FlowUsage;
import org.openats.modules.recruiting.api.ConfigurationAccess;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FlowService {
    private static final ObjectMapper JSON = new ObjectMapper().enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS);
    private final FlowMapper mapper;
    private final ConfigurationAccess config;
    private final OpeningAccess access;
    private final FlowUsage usage;
    private final CurrentStaff identity;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<PageResult<FlowVO>> queryPage(FlowQueryDTO input) {
        var actor = identity.currentStaffId();
        Long company = input.getCompanyId();
        if (actor == null) return denied();
        if (input.getOpeningId() == null && input.getDepartmentId() == null) {
            if (config.configurationGrant(company, "FLOW_READ") == null) return denied();
        } else {
            if (!identity.has("opening:bindFlow") || input.getStatus() != null && !"PUBLISHED".equals(input.getStatus()))
                return denied();
            if (input.getOpeningId() != null) {
                if (input.getDepartmentId() != null || !usage.mayBind(company, input.getOpeningId())) return denied();
            } else if (!identity.has("opening:create") || access.grants(company, actor).stream().noneMatch(g ->
                    g.permits(input.getDepartmentId(), "OPENING_CREATE") && g.actions().contains("OPENING_BIND_FLOW")))
                return denied();
            input.setStatus("PUBLISHED");
        }
        long size = input.getPageSize(), total = mapper.count(input);
        var rows = mapper.page(input, (input.getPageNum() - 1L) * size).stream().map(FlowService::view).toList();
        var result = new PageResult<FlowVO>();
        result.setPageNum(input.getPageNum().longValue());
        result.setPageSize(size);
        result.setTotal(total);
        result.setPages((total + size - 1) / size);
        result.setList(rows);
        result.setEmptyFlag(rows.isEmpty());
        return ApiResponse.ok(result);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<FlowVO> detail(FlowDetailDTO input) {
        if (config.configurationGrant(input.getCompanyId(), "FLOW_READ") == null) return denied();
        var row = mapper.detail(input.getCompanyId(), input.getFlowRevisionId());
        return row == null ? denied() : ApiResponse.ok(view(row));
    }

    static FlowVO view(FlowEntity row) {
        try {
            return new FlowVO(row.getCompanyId(), row.getFlowRevisionId(), row.getFlowKey(), row.getFlowVersion(),
                    row.getName(), row.getStatus(), row.getVersion(),
                    row.getDefinition() == null ? null : JSON.readTree(row.getDefinition()), row.getPublishedBy(),
                    Objects.toString(row.getPublishedAt(), null), row.getRetiredBy(), Objects.toString(row.getRetiredAt(), null));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("流程定义不可读");
        }
    }

    @Transactional
    public ApiResponse<FlowReceiptVO> save(FlowSaveDTO input) {
        Long company = input.getCompanyId();
        Long assignment = config.lockConfigurationGrant(company, "FLOW_EDIT");
        if (assignment == null) return denied();
        if (input.getSourceRevisionId() != null && config.configurationGrant(company, "FLOW_READ") == null) return denied();
        String invalid = FlowDefinition.validate(input.getDefinition(), false);
        if (invalid != null) return conflict(invalid);
        var key = key(company, assignment, "FLOW_SAVE", input.getRequestId(), input.getFlowRevisionId(),
                input.getSourceRevisionId(), input.getExpectedVersion(), input.getName(),
                JSON.convertValue(input.getDefinition(), Map.class));
        var prior = mapper.prior(key);
        if (prior != null) return replay(key, prior);
        boolean creating = input.getFlowRevisionId() == null;
        if (creating != (input.getExpectedVersion() == 0) || !creating && input.getSourceRevisionId() != null)
            return conflict("新建或复制请使用初始版本，编辑请指定原草稿和版本");
        FlowEntity row;
        if (creating) {
            row = new FlowEntity();
            row.setFlowVersion(mapper.nextVersion(company));
            row.setFlowKey(UUID.randomUUID().toString());
            if (input.getSourceRevisionId() != null) {
                var source = mapper.summary(company, input.getSourceRevisionId());
                if (source == null) return denied();
                row.setFlowKey(source.getFlowKey());
            }
        } else {
            row = mapper.summary(company, input.getFlowRevisionId());
            if (row == null) return denied();
            if (!"DRAFT".equals(row.getStatus()) || !input.getExpectedVersion().equals(row.getVersion()))
                return conflict("流程已变更或不是草稿，请刷新");
        }
        row.setName(input.getName().strip());
        row.setDefinition(input.getDefinition().toString());
        if ((creating ? mapper.create(row, key) : mapper.edit(row, key)) != 1)
            throw new IllegalStateException("流程保存失败");
        return remember(key, row, input.getExpectedVersion() + 1);
    }

    @Transactional
    public ApiResponse<FlowReceiptVO> publish(FlowDecisionDTO input) {
        return decide(input, true);
    }

    @Transactional
    public ApiResponse<FlowReceiptVO> retire(FlowDecisionDTO input) {
        return decide(input, false);
    }

    private ApiResponse<FlowReceiptVO> decide(FlowDecisionDTO input, boolean publish) {
        var company = input.getCompanyId();
        String action = publish ? "FLOW_PUBLISH" : "FLOW_RETIRE";
        var assignment = config.lockConfigurationGrant(company, action);
        if (assignment == null) return denied();
        var key = key(company, assignment, action, input.getRequestId(), input.getFlowRevisionId(), input.getExpectedVersion());
        var prior = mapper.prior(key);
        if (prior != null) return replay(key, prior);
        var row = mapper.detail(company, input.getFlowRevisionId());
        if (row == null) return denied();
        if (!input.getExpectedVersion().equals(row.getVersion())
                || !(publish ? "DRAFT" : "PUBLISHED").equals(row.getStatus())) return conflict("流程状态已变化，请刷新");
        if (publish) {
            var error = FlowDefinition.validate(view(row).definition(), true);
            if (error != null) return conflict(error);
        } else if (row.getFlowVersion() == 1 || usage.accepting(company, row.getFlowRevisionId())) {
            return conflict("兼容版本或接收中的职位所用流程不能停用");
        }
        if (mapper.decide(row, key) != 1) throw new IllegalStateException("流程状态写入失败");
        return remember(key, row, row.getVersion() + 1);
    }

    private FlowCommandEntity key(Long company, Long assignment, String command, String request, Object... parts) {
        var key = new FlowCommandEntity();
        key.setCommand(command);
        key.setRequestId(request);
        key.setActorId(identity.currentStaffId());
        key.setCompanyId(company);
        key.setAssignmentId(assignment);
        try {
            var reference = JSON.writeValueAsString(List.of(2, command, parts));
            var digest = MessageDigest.getInstance("SHA-256").digest(reference.getBytes(StandardCharsets.UTF_8));
            key.setContentDigest(HexFormat.of().formatHex(digest));
            return key;
        } catch (NoSuchAlgorithmException | JsonProcessingException ex) {
            throw new IllegalStateException("流程请求摘要处理失败");
        }
    }

    private ApiResponse<FlowReceiptVO> remember(FlowCommandEntity key, FlowEntity row, Long version) {
        key.setFlowRevisionId(row.getFlowRevisionId());
        key.setFlowVersion(row.getFlowVersion());
        key.setVersion(version);
        if (mapper.remember(key) != 1) throw new IllegalStateException("流程回执写入失败");
        return replay(key, key);
    }

    private static ApiResponse<FlowReceiptVO> replay(FlowCommandEntity key, FlowCommandEntity prior) {
        if (!key.getAssignmentId().equals(prior.getAssignmentId())) return denied();
        if (!key.getCommand().equals(prior.getCommand()) || !key.getContentDigest().equals(prior.getContentDigest()))
            return conflict("请求编号已用于其他内容");
        return ApiResponse.ok(new FlowReceiptVO(prior.getFlowRevisionId(), prior.getFlowVersion(), prior.getVersion()));
    }

    private static <T> ApiResponse<T> denied() {
        return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
    }

    private static <T> ApiResponse<T> conflict(String message) {
        return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR, message);
    }
}
