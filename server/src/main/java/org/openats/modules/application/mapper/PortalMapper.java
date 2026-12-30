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
    int issue(PortalAccessEntity row);
    int draft(PortalAccessEntity row);
    int expireDrafts();
    String reviewStatus(@Param("application") Long application);
    String contact(@Param("application") Long application);
    PortalAccessEntity byReference(@Param("hash") String hash);
    PortalAccessEntity bySession(@Param("hash") String hash);
    int challenge(PortalAccessEntity row);
    int authenticate(PortalAccessEntity row);
    int changeEmail(PortalAccessEntity row);
    int clearChallenge(@Param("id") long id);
    int signOut(@Param("id") long id);
    void event(@Param("id") long id, @Param("action") String action,
               @Param("purpose") String purpose, @Param("version") String version);
    List<PortalVO.Progress> progress(@Param("id") long id);
    List<PortalVO.Decision> history(@Param("id") long id, @Param("purpose") String purpose);
}
