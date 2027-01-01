package org.openats.modules.interview.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.interview.dto.InvitationDTO;
import org.openats.modules.interview.mapper.InvitationMapper;
import org.openats.modules.interview.mapper.InvitationMapper.Item;
import org.openats.modules.interview.mapper.InvitationMapper.Key;
import org.openats.modules.interview.service.InvitationEligibility.Recipient;
import org.openats.modules.interview.vo.InvitationVO;
import org.openats.modules.interview.vo.InvitationVO.Row;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
public class InvitationService {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String TEMPLATE = "INTERVIEW_V1";
    @org.springframework.beans.factory.annotation.Value("${openats.portal.mail-enabled:true}")
    private boolean mailEnabled = true;
    @org.springframework.beans.factory.annotation.Value("${openats.portal.enabled:true}")
    private boolean portalEnabled = true;
    private final CurrentStaff staff;
    private final InvitationEligibility access;
    private final InvitationMapper mapper;

    private record Reference(Long interviewId, Long itemId, String exclusion, boolean duplicate) {}

    public ApiResponse<InvitationVO.Preview> preview(InvitationDTO.Preview input) {
        var actor = staff.currentStaffId();
        if (!access.allowedCompany(input.companyId(),actor)) return denied();
        var rows = new ArrayList<Row>();
        var seen = new HashSet<Long>();
        for (Long id : input.interviewIds()) {
            var recipient = access.lookup(input.companyId(),actor,id);
            if (recipient==null || recipient.exclusion()!=null) {
                rows.add(excluded(id,recipient,null));
                continue;
            }
            var key = key(input.companyId(),id,recipient);
            var prior = mapper.find(key);
            boolean duplicate = !seen.add(id) || prior!=null;
            rows.add(new Row(id,recipient.roundNo(),masked(recipient.address()),snapshot(actor,key,recipient),
                    prior==null ? null : prior.itemId(),prior==null ? null : prior.attempt(),
                    prior==null ? "READY" : prior.status(),null,duplicate,false));
        }
        return ApiResponse.ok(new InvitationVO.Preview(TEMPLATE,rows));
    }

    @Transactional
    public ApiResponse<InvitationVO.Batch> submit(InvitationDTO.Submit input) {
        if (!mailEnabled || !portalEnabled) return ApiResponse.userErrorParam("邮件已停用，请联系招聘人员");
        var actor = staff.currentStaffId();
        var company = input.companyId();
        if (actor==null || !access.lock(company) || !access.allowedCompany(company,actor)) return denied();
        String digest = InterviewDigest.of(input.templateVersion(),encode(input.items()));
        var prior = mapper.prior(company,actor,input.requestId());
        if (prior!=null) {
            if (!prior.requestDigest().equals(digest)) return ApiResponse.userErrorParam("请求编号已用于其他内容");
            return ApiResponse.ok(display(prior));
        }
        if (!TEMPLATE.equals(input.templateVersion())) return ApiResponse.userErrorParam("请重新预览邀约模板");
        var refs = new ArrayList<Reference>();
        for (var selection : input.items()) {
            Long id = selection.interviewId();
            var recipient = access.lookup(company,actor,id);
            if (recipient==null || recipient.exclusion()!=null) {
                refs.add(new Reference(id,null,recipient==null ? "UNAVAILABLE" : recipient.exclusion(),false));
                continue;
            }
            var key = key(company,id,recipient);
            if (!snapshot(actor,key,recipient).equals(selection.snapshot())) {
                refs.add(new Reference(id,null,"CHANGED",false));
                continue;
            }
            Long created = mapper.enqueue(key,recipient.consentId(),actor);
            Long itemId = created!=null ? created : mapper.find(key).itemId();
            refs.add(new Reference(id,itemId,null,created==null));
        }
        return ApiResponse.ok(display(mapper.insertBatch(company,actor,input.requestId(),digest,encode(refs))));
    }

    public ApiResponse<InvitationVO.Batch> detail(InvitationDTO.Detail input) {
        var actor = staff.currentStaffId();
        if (!access.allowedCompany(input.companyId(),actor)) return denied();
        var row = mapper.detail(input.companyId(),actor,input.batchId());
        return row==null ? denied() : ApiResponse.ok(display(row));
    }

    public ApiResponse<InvitationVO.Page> queryPage(InvitationDTO.Query input) {
        var actor = staff.currentStaffId();
        if (!access.allowedCompany(input.companyId(),actor)) return denied();
        var rows = mapper.page(input.companyId(),actor,(long)(input.pageNum()-1)*input.pageSize(),input.pageSize());
        return ApiResponse.ok(new InvitationVO.Page(rows.stream().map(this::display).toList(),
                mapper.total(input.companyId(),actor)));
    }

    @Transactional
    public ApiResponse<InvitationVO.Batch> retry(InvitationDTO.Retry input) {
        if (!mailEnabled || !portalEnabled) return ApiResponse.userErrorParam("邮件已停用，请联系招聘人员");
        var actor = staff.currentStaffId();
        var company = input.companyId();
        if (actor==null || !access.lock(company) || !access.allowedCompany(company,actor)) return denied();
        var batch = mapper.detail(company,actor,input.batchId());
        if (batch==null || Arrays.stream(references(batch)).noneMatch(r -> input.itemId().equals(r.itemId()))) return denied();
        var item = mapper.item(company,input.itemId());
        if (item==null || !valid(item,access.lookup(company,actor,item.interviewId()))) return denied();
        if (item.attempt()!=input.attempt() || !"FAILED".equals(item.status()) || mapper.retry(item,actor)!=1)
            return ApiResponse.userErrorParam("仅当前明确失败的尝试可重试");
        return ApiResponse.ok(display(batch));
    }

    @Transactional
    public ApiResponse<InvitationVO.Batch> bounce(InvitationDTO.Bounce input) {
        var actor=staff.currentStaffId();
        var company=input.companyId();
        if (actor==null || !access.lock(company) || !access.allowedCompany(company,actor)) return denied();
        var batch=mapper.detail(company,actor,input.batchId());
        if (batch==null || Arrays.stream(references(batch)).noneMatch(r -> input.itemId().equals(r.itemId()))) return denied();
        var item=mapper.item(company,input.itemId());
        if (item==null || !actor.equals(item.actorId())) return denied();
        var recipient=access.lookup(company,actor,item.interviewId());
        if (recipient==null) return denied();
        if (item.attempt()!=input.attempt()) return ApiResponse.userErrorParam("投递记录已变化，请刷新");
        if ("BOUNCED".equals(item.status())) {
            if (!mapper.sameBounce(company,input.itemId(),actor,input.attempt(),input.reason()))
                return ApiResponse.userErrorParam("投递记录已变化，请刷新");
        } else {
            if (!valid(item,recipient)) return denied();
            if (mapper.bounce(company,input.itemId(),actor,input.attempt(),input.reason())!=1)
                return ApiResponse.userErrorParam("投递记录已变化，请刷新");
        }
        return ApiResponse.ok(display(batch));
    }

    private InvitationVO.Batch display(InvitationMapper.Batch batch) {
        var results = new ArrayList<Row>();
        for (var ref : references(batch)) {
            var recipient = access.lookup(batch.companyId(),batch.actorId(),ref.interviewId());
            if (recipient==null || ref.itemId()==null) {
                results.add(excluded(ref.interviewId(),recipient,ref.exclusion()));
                continue;
            }
            var item = mapper.item(batch.companyId(),ref.itemId());
            if (item==null || !ref.interviewId().equals(item.interviewId())) {
                results.add(excluded(null,null,null));
                continue;
            }
            boolean current = valid(item,recipient);
            results.add(new Row(ref.interviewId(),recipient.roundNo(),current ? masked(recipient.address()) : null,
                    null,item.itemId(),item.attempt(),item.status(),current ? null
                    : recipient.exclusion()!=null ? recipient.exclusion() : "CHANGED",
                    ref.duplicate(),current && "FAILED".equals(item.status())));
        }
        return new InvitationVO.Batch(batch.companyId(),batch.batchId(),batch.createdAt(),TEMPLATE,results);
    }

    static boolean valid(Item item, Recipient recipient) {
        return recipient!=null && recipient.exclusion()==null && item.applicationId().equals(recipient.applicationId())
                && item.scheduleVersion().equals(recipient.version()) && item.accessId().equals(recipient.accessId())
                && item.consentId().equals(recipient.consentId());
    }

    private static Row excluded(Long id, Recipient recipient, String reason) {
        if (recipient==null || "UNAVAILABLE".equals(reason))
            return new Row(null,null,null,null,null,null,"EXCLUDED","UNAVAILABLE",false,false);
        return new Row(id,recipient.roundNo(),null,null,null,null,"EXCLUDED",
                reason!=null ? reason : recipient.exclusion(),false,false);
    }

    private static String masked(String address) {
        int at = address.lastIndexOf('@');
        if (at<1 || at+1>=address.length()) return "***";
        return address.substring(0,1)+"***@"+address.charAt(at+1)+"***";
    }

    private static Key key(Long company, Long interview, Recipient recipient) {
        return new Key(company,recipient.applicationId(),interview,recipient.version(),recipient.accessId());
    }

    private static String snapshot(Long actor, Key key, Recipient recipient) {
        return InterviewDigest.of(TEMPLATE,actor,key.companyId(),key.applicationId(),key.interviewId(),
                key.scheduleVersion(),key.accessId(),recipient.consentId());
    }

    private static String encode(Object value) {
        try {
            return JSON.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("邀约批次写入失败",e);
        }
    }

    private static Reference[] references(InvitationMapper.Batch batch) {
        try {
            return JSON.readValue(batch.items(),Reference[].class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("邀约批次读取失败",e);
        }
    }

    private static <T> ApiResponse<T> denied() {
        return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
    }
}
