package org.openats.modules.application.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.api.Questionnaires;
import org.openats.modules.application.dto.FormDTO.*;
import org.openats.modules.application.mapper.FormMapper;
import org.openats.modules.application.mapper.FormMapper.*;
import org.openats.modules.recruiting.api.ConfigurationAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FormService implements Questionnaires {
    private static final ObjectMapper JSON = new ObjectMapper();
    private final FormMapper mapper;
    private final ConfigurationAccess access;
    private final CurrentStaff staff;

    public record Receipt(long formRevisionId,int revision,long version) {}
    public record Revision(long formRevisionId,int revision,long version,String status,Long sourceRevisionId,
                           JsonNode definition) {}

    private static <T> ApiResponse<T> denied() {
        return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
    }

    private static ApiResponse<Receipt> replay(Prior prior,Long grant,String digest,int version) {
        if (!grant.equals(prior.assignmentId())) return denied();
        if (!digest.equals(prior.digest())) return ApiResponse.userErrorParam("请求内容已变化");
        return ApiResponse.ok(new Receipt(prior.formRevisionId(),prior.revision(),version));
    }

    @Transactional(readOnly=true)
    public ApiResponse<List<Revision>> history(History input) {
        if (access.configurationGrant(input.companyId(),"FORM_READ")==null) return denied();
        return ApiResponse.ok(mapper.history(input).stream().map(row -> new Revision(row.formRevisionId(),
                row.revision(),row.version(),row.status(),row.sourceRevisionId(),read(row.definition()))).toList());
    }

    @Transactional
    public ApiResponse<Receipt> save(Save input) {
        Long company = input.companyId(), actor = staff.currentStaffId();
        Long grant = access.lockConfigurationGrant(company,"FORM_EDIT");
        if (grant==null || actor==null) return denied();
        if ("INTERVIEW".equals(input.kind()) != "DEFAULT".equals(input.code())) return ApiResponse.userErrorParam();
        try {
            FormRules.definition(input.kind(),input.definition());
        } catch (IllegalArgumentException invalid) {
            return ApiResponse.userErrorParam(invalid.getMessage());
        }
        String definition = FormRules.canonical(input.definition()).toString();
        String digest = ApplicationService.digest(input.kind(),input.code(),input.expectedRevision(),input.sourceRevisionId(),definition);
        var prior = mapper.saved(company,actor,input.requestId());
        if (prior!=null) return replay(prior,grant,digest,1);
        if (input.sourceRevisionId()!=null) {
            var source = mapper.find(company,input.sourceRevisionId());
            if (source==null || !source.kind().equals(input.kind()) || !source.code().equals(input.code())) return denied();
        }
        if (input.expectedRevision()!=mapper.latest(company,input.kind(),input.code()))
            return ApiResponse.userErrorParam("表单已换版，请重新载入并确认新版");
        if (mapper.typeChanged(input,definition)) return ApiResponse.userErrorParam("更改字段类型请使用新编号");
        long id = mapper.save(input,actor,grant,definition,digest);
        return ApiResponse.ok(new Receipt(id,input.expectedRevision()+1,1));
    }

    @Transactional
    public ApiResponse<Receipt> publish(Publish input) {
        Long company = input.companyId(), actor = staff.currentStaffId();
        Long grant = access.lockConfigurationGrant(company,"FORM_PUBLISH");
        if (grant==null || actor==null) return denied();
        String digest = ApplicationService.digest(input.formRevisionId(),input.expectedVersion());
        var prior = mapper.published(company,actor,input.requestId());
        if (prior!=null) return replay(prior,grant,digest,2);
        var row = mapper.find(company,input.formRevisionId());
        if (row==null) return denied();
        if (!"DRAFT".equals(row.status()) || input.expectedVersion()!=row.version()
                || row.revision()!=mapper.latest(company,row.kind(),row.code()))
            return ApiResponse.userErrorParam("表单已换版，请重新载入并确认新版");
        FormRules.definition(row.kind(),read(row.definition()));
        mapper.retire(company,row.kind(),row.code());
        if (mapper.publish(input,actor,grant,digest)!=1) throw new IllegalStateException("发布失败");
        if ("APPLICATION".equals(row.kind())) mapper.bindPublications(company,row.code(),row.formRevisionId());
        return ApiResponse.ok(new Receipt(row.formRevisionId(),row.revision(),row.version()+1));
    }

    @Override
    public JsonNode read(String json) {
        if (json==null) return JSON.createObjectNode();
        try { return JSON.readTree(json); }
        catch (JsonProcessingException corrupt) { throw new IllegalStateException("表单无法读取"); }
    }

    @Override
    public Map<Long,Snapshot> snapshots(Long company,String kind,Collection<Long> ids) {
        if (ids.isEmpty()) return Map.of();
        var result = new HashMap<Long,Snapshot>();
        for (var row : mapper.snapshots(company,kind,ids))
            result.put(row.formRevisionId(),new Snapshot(row.formRevisionId(),row.revision(),read(row.definition())));
        if (!result.keySet().containsAll(ids)) throw new IllegalStateException("表单无法读取");
        return result;
    }

    Snapshot application(Long company,Long id) {
        return id==null ? null : snapshots(company,"APPLICATION",List.of(id)).get(id);
    }

    @Override
    public String answers(String kind,Snapshot form,Long expectedId,JsonNode input,boolean submit) {
        if (!Objects.equals(form==null ? null : form.formRevisionId(),expectedId))
            throw new IllegalArgumentException("表单已换版，请重新载入并确认新版");
        if (form==null) {
            if (input!=null && (!input.isObject() || !input.isEmpty())) throw new IllegalArgumentException("申请字段与岗位不符");
            return "{}";
        }
        return FormRules.project(form.definition(),input==null ? JSON.createObjectNode() : input,submit,true).toString();
    }
}
