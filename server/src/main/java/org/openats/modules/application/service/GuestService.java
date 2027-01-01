package org.openats.modules.application.service;

import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.dto.GuestDTO;
import org.openats.modules.application.dto.PortalDTO;
import org.openats.modules.application.entity.PortalAccessEntity;
import org.openats.modules.application.mapper.GuestMapper;
import org.openats.modules.application.mapper.IntakeMapper;
import org.openats.modules.application.mapper.PortalMapper;
import org.openats.modules.opening.api.PublicOpenings;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

/** Guest possession authorizes one intake and never establishes a verified e-mail identity. */
@Service
@Transactional
@RequiredArgsConstructor
public class GuestService {
    private final GuestMapper grants;
    private final PortalMapper portal;
    private final IntakeMapper intake;
    private final PortalService portals;
    private final PublicOpenings jobs;

    @Value("${openats.careers.draft-days:7}") private int days;
    @Value("${openats.careers.asset-hours:24}") private int hours;
    @Value("${openats.careers.session-minutes:30}") private int minutes;

    @jakarta.annotation.PostConstruct
    void validate() {
        if (days<1 || days>365 || hours<1 || hours>8760 || minutes<1 || minutes>1440)
            throw new IllegalArgumentException("Invalid careers retention configuration");
    }

    public record Access(String session, Long publicationId, String validUntil,
                         int draftDays, int assetHours, int sessionMinutes) {}

    public ApiResponse<Access> start(GuestDTO.Start request, String ip) {
        if (portals.limited("guestStart",ip,30)) return PortalService.invalid();
        var email=request.email().toLowerCase(Locale.ROOT);
        var hash=PortalService.digest("draft:"+request.credential());
        var previous=grants.started(request.requestId().toString());
        if (previous!=null) {
            var row=grants.lock(hash,null);
            if (row==null || !previous.equals(row.getAccessId()) || !email.equalsIgnoreCase(row.getEmail())
                    || !request.publicationId().equals(row.getPublicationId())) return PortalService.invalid();
            return open(row);
        }
        var created=portals.draft(new PortalDTO.Draft(request.publicationId(),email),ip);
        if (!created.getOk()) return ApiResponse.error(created);
        // This independent random reference never leaves the server.
        var row=portal.byReference(PortalService.digest(created.getData()));
        if (row==null || jobs.intake(row.getCompanyId(),request.publicationId(),true)==null ||
                grants.create(row.getAccessId(),row.getCompanyId(),row.getPublicationId(),request.requestId().toString(),hash,days)!=1) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return PortalService.invalid();
        }
        renew(row.getAccessId());
        return open(row);
    }

    public ApiResponse<Access> resume(GuestDTO.Resume request, String ip) {
        if (portals.limited("guestResume",ip,30)) return PortalService.invalid();
        var row=grants.lock(PortalService.digest("draft:"+request.credential()),null);
        if (row==null || row.getApplicationId()!=null && !portal.activeApplication(row)) return PortalService.invalid();
        return open(row);
    }

    private ApiResponse<Access> open(PortalAccessEntity row) {
        var access=row.getAccessId();
        String session="g."+PortalService.token();
        if (grants.rotate(access,PortalService.digest(session),minutes)!=1) return PortalService.invalid();
        return ApiResponse.ok(new Access(session,row.getPublicationId(),grants.expires(access),days,hours,minutes));
    }

    static boolean guest(String session) {
        return session!=null && session.startsWith("g.");
    }

    PortalAccessEntity access(String session) {
        if (!guest(session) || session.length()!=34) return null;
        var row=grants.lock(null,PortalService.digest(session));
        if (row==null || row.getApplicationId()!=null && !portal.activeApplication(row)) return null;
        return row;
    }

    void renew(Long id) {
        if (grants.renew(id,days)!=1) throw new IllegalStateException("Draft no longer editable");
    }

    void asset(Long id, String file) {
        if (grants.expireAsset(id,file,hours)!=1) throw new IllegalStateException("Upload no longer editable");
    }

    public ApiResponse<Void> exit(String session, boolean discard) {
        var row=access(session);
        if (row==null) return PortalService.invalid();
        var saved=intake.find(row.getAccessId());
        if (discard && (row.getApplicationId()!=null || saved!=null && saved.getSubmittedAt()!=null))
            return PortalService.invalid();
        if (grants.exit(row.getAccessId(),discard)!=1) throw new IllegalStateException("Guest scope changed");
        if (discard) portal.expireDrafts();
        return ApiResponse.ok();
    }
}
