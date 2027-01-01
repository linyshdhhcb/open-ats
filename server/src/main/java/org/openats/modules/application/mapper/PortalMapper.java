package org.openats.modules.application.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.application.entity.PortalAccessEntity;
import org.openats.modules.application.vo.PortalVO;

@Mapper
public interface PortalMapper {
    record Target(Long visitId, Long version, Integer flowVersion, String stage, Long assignmentId, Long owner, Long pauseId) {}
    Target target(Long application);
    String supplementRequest(Long application);
    String withdrawal(Long application);
    int withdraw(Long application, Long access, Long visit, boolean pending);
    @org.apache.ibatis.annotations.Select("""
        SELECT coalesce((SELECT e.result FROM t_privacy_event e JOIN t_privacy_request r USING(company_id,request_id)
            WHERE r.application_id=#{application} AND r.purpose=#{purpose} AND e.object_type='PURPOSE'
            ORDER BY e.event_id DESC LIMIT 1),'ACTIVE')
        """)
    String purposeState(Long application, String purpose);
    int clearProofs(boolean sessions);
    int clearAccountProofs(boolean sessions);
    int stopInvitations();
    int stopContact(Long application);
    int issue(PortalAccessEntity row);
    int draft(PortalAccessEntity row);
    int expireDrafts();
    String reviewStatus(@Param("application") Long application);
    String contact(@Param("application") Long application);
    PortalAccessEntity lockReference(@Param("hash") String hash);
    PortalAccessEntity lockSession(@Param("hash") String hash);
    @org.apache.ibatis.annotations.Select("""
        SELECT EXISTS (SELECT FROM t_application
            WHERE company_id=#{companyId} AND application_id=#{applicationId} AND privacy_state='ACTIVE')
        """)
    @org.apache.ibatis.annotations.Options(useCache=false,flushCache=org.apache.ibatis.annotations.Options.FlushCachePolicy.TRUE)
    boolean activeApplication(PortalAccessEntity access);

    // A concurrent intake can bind the locked access to a newly committed application.
    // Resolve its visibility with a fresh statement after acquiring the portal row lock.
    private PortalAccessEntity active(PortalAccessEntity row) {
        return row==null || row.getApplicationId()==null || activeApplication(row) ? row : null;
    }
    default PortalAccessEntity byReference(String hash) { return active(lockReference(hash)); }
    default PortalAccessEntity bySession(String hash) { return active(lockSession(hash)); }
    int challenge(PortalAccessEntity row);
    int authenticate(PortalAccessEntity row);
    int changeEmail(PortalAccessEntity row);
    int revokeGuest(Long access);
    int clearChallenge(@Param("id") long id);
    int signOut(@Param("id") long id);
    void event(@Param("id") long id, @Param("action") String action,
               @Param("purpose") String purpose, @Param("version") String version);
    List<PortalVO.Progress> progress(@Param("id") long id);
    List<PortalVO.Decision> history(@Param("id") long id, @Param("purpose") String purpose);
}
