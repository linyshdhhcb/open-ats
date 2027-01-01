package org.openats.modules.application.service;

import java.util.*;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.dto.PortalDTO;
import org.openats.modules.application.mapper.AccountMapper;
import org.openats.modules.application.mapper.PortalMapper;
import org.openats.modules.notification.api.PortalMail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static org.openats.modules.application.service.PortalService.*;

@Service
@RequiredArgsConstructor
public class AccountService {
    private final AccountMapper accounts;
    private final PortalMapper access;
    private final PortalService portal;
    private final PortalMail mail;
    private final BrandService brand;
    @org.springframework.beans.factory.annotation.Value("${openats.portal.enabled:true}") private boolean enabled=true;
    @org.springframework.beans.factory.annotation.Value("${openats.portal.mail-enabled:true}") private boolean mailEnabled=true;
    @org.springframework.beans.factory.annotation.Value("${openats.portal.manual-review:false}") private boolean manualReview;

    public Map<String,String> site() {
        var site = brand.publicSite();
        if (!enabled) site.put("portalDisabled","true");
        if (!mailEnabled) site.put("mailDisabled","true");
        if (manualReview && enabled && mailEnabled) site.put("manualReview","true");
        return site;
    }

    @Transactional
    public ApiResponse<Void> request(String address,String ip) {
        String email=address.trim().toLowerCase(Locale.ROOT);
        if (!validAddress(email) || portal.limited("request",ip,30) || portal.limited("mail",email,8))
            return ApiResponse.userErrorParam("请检查邮箱或稍后再试");
        accounts.clean();
        String code=token();
        accounts.challenge(email,digest(code));
        if (!mail.deliver(email,"候选人账号登录",code)) {
            accounts.invalidate(email,digest(code));
            return ApiResponse.userErrorParam("邮件发送失败，请稍后重试");
        }
        return ApiResponse.ok();
    }

    @Transactional
    public ApiResponse<String> login(String address,String proof,String personal,boolean enroll,String ip) {
        String email=address.trim().toLowerCase(Locale.ROOT);
        if (portal.limited("accountVerify",ip,40) || portal.limited("accountProof",email,12)) return invalid();
        String session=token();
        if (accounts.verify(email,digest(proof),digest(session),digest("personal:"+personal),enroll)!=1) return invalid();
        accounts.closeAll(accounts.current(digest(session)).id());
        return ApiResponse.ok(session);
    }

    @Transactional
    public ApiResponse<List<AccountMapper.Item>> mine(String session) {
        var account=accounts.current(digest(session));
        return account==null ? invalid() : ApiResponse.ok(accounts.items(account.id()));
    }

    @Transactional
    public ApiResponse<String> draft(String session,Long publication,String ip) {
        var account=accounts.current(digest(session));
        if (account==null) return invalid();
        var draft=portal.draft(new PortalDTO.Draft(publication,account.email()),ip);
        if (draft.getData()==null) return draft;
        var row=access.byReference(digest(draft.getData()));
        if (accounts.bind(account.id(),row.getAccessId(),account.email())!=1)
            throw new IllegalStateException("草稿关联失败");
        return open(session,row.getAccessId());
    }

    @Transactional
    public ApiResponse<Void> bind(String session,PortalDTO.Verification input,String ip) {
        var account=accounts.current(digest(session));
        if (account==null || portal.limited("bind",ip,25)) return invalid();
        var row=access.byReference(digest(input.reference()));
        if (row==null || !row.isProofLive() || row.getPendingEmail()!=null ||
                !digest(input.proof()).equals(row.getProofHash()) ||
                accounts.bind(account.id(),row.getAccessId(),account.email())!=1) return invalid();
        access.signOut(row.getAccessId());
        access.event(row.getAccessId(),"VERIFIED",null,null);
        return ApiResponse.ok();
    }

    @Transactional
    public ApiResponse<String> open(String session,Long id) {
        var account=accounts.current(digest(session));
        String key=token();
        if (account==null || accounts.open(account.id(),id,digest(key))!=1) return invalid();
        access.event(id,"VERIFIED",null,null);
        return ApiResponse.ok(key);
    }

    @Transactional
    public ApiResponse<Void> logout(String session) {
        var account=accounts.current(digest(session));
        if (account!=null) {
            accounts.closeAll(account.id());
            accounts.logout(account.id());
        }
        return ApiResponse.ok();
    }
}
