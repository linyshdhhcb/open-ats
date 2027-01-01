package org.openats.modules.application.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.dto.PortalDTO;
import org.openats.modules.application.entity.PortalAccessEntity;
import org.openats.modules.application.mapper.ApplicationMapper;
import org.openats.modules.application.mapper.PortalMapper;
import org.openats.modules.application.vo.PortalVO;
import org.openats.modules.notification.api.PortalMail;
import org.openats.modules.opening.api.ApplicationAccess;
import org.openats.modules.opening.api.PublicOpenings;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PortalService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String NOTICE = "TALENT-1";
    private static final String CONTACT = "INTERVIEW_CONTACT";
    private static final String CONTACT_NOTICE = "INTERVIEW-1";
    static final java.util.Map<String,String> PURPOSE_NOTICES = java.util.Map.of("TALENT",NOTICE,CONTACT,CONTACT_NOTICE);
    private final PortalMapper portal;
    private final org.openats.modules.application.mapper.TalentMapper talent;
    private final org.openats.modules.application.api.Joining joining;

    @Transactional
    public ApiResponse<PortalVO> joining(String session, org.openats.modules.application.api.Joining.Command input) {
        var user=portal.bySession(digest(session));
        if (user==null || user.getApplicationId()==null || !joining.apply(user.getCompanyId(),
                user.getApplicationId(),user.getAccessId(),input)) return invalid();
        return profile(user);
    }

    private final org.openats.modules.application.api.OnlineOffer online;

    @Transactional
    public ApiResponse<PortalVO> respond(String session, org.openats.modules.application.api.OnlineOffer.Reply reply) {
        var user = portal.bySession(digest(session));
        if (user == null || user.getApplicationId() == null) return invalid();
        if (!online.respond(user.getCompanyId(),user.getApplicationId(),user.getAccessId(),reply))
            return ApiResponse.userErrorParam("录用状态或版本已变化，请刷新并核对答复");
        return profile(user);
    }
    private final org.openats.modules.application.mapper.FlowMapper flows;

    @Transactional
    public ApiResponse<PortalVO> withdraw(String session, Long version) {
        var user = portal.bySession(digest(session));
        if (user == null || user.getApplicationId() == null) return invalid();
        Long id = user.getApplicationId();
        if (portal.withdrawal(id) != null) return profile(user);
        if (applications.lockApplication(user.getCompanyId(), id) == null) return invalid();
        var row = portal.target(id);
        if (row == null || !row.version().equals(version)) return ApiResponse.userErrorParam("进度已更新，请刷新后确认");
        boolean pending = "WAIT_RESPONSE".equals(row.stage()) || "PENDING_ARRIVAL".equals(row.stage());
        if (!pending) {
            var definition = new BoardDefinition(flows.byVersion(user.getCompanyId(), row.flowVersion()));
            if (!definition.ordinary(row.stage())) return ApiResponse.userErrorParam("当前阶段请联系招聘负责人办理");
            var key = new org.openats.modules.application.entity.RegistrationEntity();
            key.setApplicationId(id);
            key.setCompanyId(user.getCompanyId());
            key.setAssignmentId(row.assignmentId());
            key.setActorId(row.owner());
            key.setStage("WITHDRAWN");
            key.setSourceStage(row.stage());
            key.setFlowVersion(row.flowVersion());
            key.setVersion(row.version()+1);
            key.setCommand("WITHDRAW");
            key.setReasonCode("WITHDRAW");
            key.setSourceVisitId(row.visitId());
            key.setPauseId(row.pauseId());
            if (applications.finishSource(key)!=1 || applications.eliminate(key)!=1
                    || row.pauseId()!=null && applications.finishPause(key,"本人门户撤回")!=1)
                throw new IllegalStateException("撤回状态更新失败");
        }
        portal.withdraw(id,user.getAccessId(),row.visitId(),pending);
        portal.stopContact(id);
        return profile(user);
    }
    private final org.openats.modules.application.api.Booking booking;

    @Transactional
    public ApiResponse<PortalVO> book(String session, org.openats.modules.application.dto.PortalDTO.Book input) {
        var user = portal.bySession(digest(session));
        if (user == null || user.getApplicationId() == null) return invalid();
        if (input.cancel()) {
            if (input.previous()!=null || !booking.cancelSelected(user.getApplicationId(), input.optionId(), input.arrangementVersion()))
                return ApiResponse.userErrorParam("面试安排已变化，请刷新");
        } else if (!booking.choose(user.getApplicationId(), input.optionId(), input.previous(), input.arrangementVersion()))
            return ApiResponse.userErrorParam("时段已变化或已被预约，请刷新后重选");
        return profile(user);
    }
    private final ApplicationMapper applications;
    private final ApplicationService service;
    private final CurrentStaff staff;
    private final ApplicationAccess openings;
    private final PublicOpenings publications;
    private final PortalMail mail;
    private final StringRedisTemplate redis;

    static String token() {
        byte[] random = new byte[24];
        RANDOM.nextBytes(random);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(random);
    }

    static String digest(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    static <T> ApiResponse<T> invalid() {
        return ApiResponse.userErrorParam("凭据无效或已过期，请重新核验");
    }

    boolean limited(String category, String value, long maximum) {
        String key = "openats:portal:" + category + ":" + digest(value.toLowerCase(Locale.ROOT));
        var count = redis.opsForValue().increment(key);
        if (count == null) return true;
        if (count == 1 || redis.getExpire(key) < 0) redis.expire(key, Duration.ofMinutes(10));
        return count > maximum;
    }

    @Transactional
    public ApiResponse<String> issue(Long applicationId) {
        var scope = openings.applicationScope(applications.opening(applicationId), ApplicationAccess.Operation.REGISTER);
        if (scope == null || scope.restricted() || !scope.contact() || !staff.has("application:query"))
            return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
        var detail = service.detail(applicationId).getData();
        if (detail == null) return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
        if (!validAddress(detail.getEmail())) return ApiResponse.userErrorParam("请先由 HR 核实有效邮箱");
        var row = new PortalAccessEntity();
        row.setCompanyId(scope.companyId());
        row.setApplicationId(applicationId);
        row.setIssuedBy(scope.actorId());
        row.setEmail(detail.getEmail());
        String reference = token();
        row.setReferenceHash(digest(reference));
        portal.issue(row);
        record(row, "ISSUED");
        return ApiResponse.ok(reference);
    }

    static boolean validAddress(String address) {
        if (address == null || address.isBlank() || address.length() > 120) return false;
        try {
            var parsed = new jakarta.mail.internet.InternetAddress(address, true);
            parsed.validate();
            return address.equals(parsed.getAddress()) && !parsed.isGroup();
        } catch (jakarta.mail.internet.AddressException ex) {
            return false;
        }
    }

    @Transactional
    public ApiResponse<String> draft(PortalDTO.Draft input, String ip) {
        var company = publications.acceptingCompany(input.publicationId());
        if (company == null || !validAddress(input.email())) return ApiResponse.userErrorParam("请核对职位及邮箱");
        if (limited("draft", ip, 20) || limited("draftEmail", input.email(), 5))
            return ApiResponse.userErrorParam("请求频繁，请稍后重试");
        portal.expireDrafts();
        var row = new PortalAccessEntity();
        row.setCompanyId(company);
        row.setPublicationId(input.publicationId());
        row.setEmail(input.email());
        String reference = token();
        row.setReferenceHash(digest(reference));
        portal.draft(row);
        record(row, "ISSUED");
        return ApiResponse.ok(reference);
    }

    @Transactional
    public ApiResponse<Void> request(PortalDTO.Reference input, String ip) {
        if (limited("request", ip, 30)) return invalid();
        var row = portal.byReference(digest(input.reference()));
        if (row == null) return invalid();
        return send(row, null);
    }

    @Transactional
    public ApiResponse<Void> review(PortalDTO.Reference input, String ip) {
        if (limited("review", ip, 10)) return invalid();
        var row = portal.byReference(digest(input.reference()));
        if (row != null && row.getApplicationId() != null
                && !"REVIEW_REQUEST".equals(portal.reviewStatus(row.getApplicationId()))) {
            record(row, "REVIEW_REQUEST");
        }
        // A request for help never discloses whether a record exists or changes its contact.
        return ApiResponse.ok();
    }

    private ApiResponse<Void> send(PortalAccessEntity row, String next) {
        if (limited("mail", row.getEmail(), 8) || next != null && limited("mail", next, 8))
            return ApiResponse.userErrorParam("发送频繁，请稍后重试");
        String proof = token();
        String replacement = next == null ? null : token();
        row.setProofHash(digest(proof));
        row.setPendingEmail(next);
        row.setNewProofHash(next == null ? null : digest(replacement));
        portal.challenge(row);
        // Hold the access row through bounded synchronous delivery. No queued copy of the secret.
        boolean sent = mail.deliver(row.getEmail(), next == null ? "本人访问" : "确认更换联系邮箱", proof);
        if (sent && next != null) sent = mail.deliver(next, "确认新联系邮箱", replacement);
        if (!sent) {
            portal.clearChallenge(row.getAccessId());
            record(row, "DELIVERY_FAILED");
            return ApiResponse.userErrorParam("无法投递核验邮件，请联系招聘人员核实");
        }
        return ApiResponse.ok();
    }

    @Transactional
    public ApiResponse<String> verify(PortalDTO.Verification input, String ip) {
        if (limited("verify", ip, 60)) return invalid();
        var row = portal.byReference(digest(input.reference()));
        if (row == null || row.getPendingEmail() != null || !row.isProofLive()
                || !digest(input.proof()).equals(row.getProofHash())) return invalid();
        String session = token();
        row.setSessionHash(digest(session));
        if (portal.authenticate(row) != 1) return invalid();
        record(row, "VERIFIED");
        return ApiResponse.ok(session);
    }

    @Transactional
    public ApiResponse<PortalVO> profile(String session) {
        var row = portal.bySession(digest(session));
        return row == null ? invalid() : profile(row);
    }

    private ApiResponse<PortalVO> profile(PortalAccessEntity row) {
        var target = row.getApplicationId() == null ? null : portal.target(row.getApplicationId());
        return ApiResponse.ok(new PortalVO(row.getEmail(), row.getApplicationId(), row.getPublicationId(),
                NOTICE, portal.history(row.getAccessId(),"TALENT"), CONTACT_NOTICE,
                portal.history(row.getAccessId(),CONTACT), portal.progress(row.getAccessId()), booking.options(row.getApplicationId()),
                target == null ? null : target.version(), portal.withdrawal(row.getApplicationId()), online.current(row.getApplicationId()),
                target == null ? null : portal.supplementRequest(row.getApplicationId()), booking.cancelledRounds(row.getApplicationId()),joining.plan(row.getApplicationId()),online.notice(row.getApplicationId())));
    }

    @Transactional
    public ApiResponse<Void> change(String session, PortalDTO.Change input) {
        var row = portal.bySession(digest(session));
        if (row == null) return invalid();
        if (!validAddress(input.email()) || row.getEmail().equalsIgnoreCase(input.email()))
            return ApiResponse.userErrorParam("请填写其他有效邮箱");
        return send(row, input.email());
    }

    @Transactional
    public ApiResponse<String> confirm(String session, PortalDTO.Confirmation input) {
        var row = portal.bySession(digest(session));
        if (row == null || !row.isProofLive() || row.getPendingEmail() == null
                || !digest(input.oldProof()).equals(row.getProofHash())
                || !digest(input.newProof()).equals(row.getNewProofHash())) return invalid();
        return rotateContact(row);
    }

    ApiResponse<String> rotateContact(PortalAccessEntity row) {
        String reference = token();
        row.setReferenceHash(digest(reference));
        if (portal.changeEmail(row) != 1) {
            org.springframework.transaction.interceptor.TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return invalid();
        }
        portal.revokeGuest(row.getAccessId());
        var history = portal.history(row.getAccessId(),CONTACT);
        if (!history.isEmpty() && "GRANT".equals(history.get(0).action()))
            portal.event(row.getAccessId(),"REVOKE",CONTACT,CONTACT_NOTICE);
        if (row.getApplicationId()!=null) portal.stopContact(row.getApplicationId());
        record(row, "CHANGE_EMAIL");
        return ApiResponse.ok(reference);
    }

    @Transactional
    public ApiResponse<PortalVO> consent(String session, PortalDTO.Consent input) {
        var row = portal.bySession(digest(session));
        boolean contact = CONTACT.equals(input.purpose());
        if (row == null || row.getApplicationId() == null
                || !input.noticeVersion().equals(PURPOSE_NOTICES.get(input.purpose()))) return invalid();
        if (applications.lockApplication(row.getCompanyId(),row.getApplicationId())==null) return invalid();
        if (input.granted() && (!"ACTIVE".equals(portal.purposeState(row.getApplicationId(),input.purpose()))
                || contact && portal.withdrawal(row.getApplicationId())!=null)) return invalid();
        var history = portal.history(row.getAccessId(),input.purpose());
        long latest = history.isEmpty() ? 0 : history.get(0).eventId();
        if (input.expectedEvent() != latest) return ApiResponse.userErrorParam("授权记录已更新，请刷新");
        boolean granted = !history.isEmpty() && "GRANT".equals(history.get(0).action());
        if (granted != input.granted()) {
            portal.event(row.getAccessId(), input.granted() ? "GRANT" : "REVOKE", input.purpose(), input.noticeVersion());
            if (!contact && !input.granted()) talent.revoke(row.getApplicationId());
            if (contact && !input.granted()) portal.stopContact(row.getApplicationId());
        }
        return profile(row);
    }

    @Transactional
    public ApiResponse<Void> logout(String session) {
        var row = portal.bySession(digest(session));
        if (row != null) {
            portal.signOut(row.getAccessId());
            record(row, "SIGN_OUT");
        }
        return ApiResponse.ok();
    }

    private void record(PortalAccessEntity row, String action) {
        portal.event(row.getAccessId(), action, null, null);
    }
}
