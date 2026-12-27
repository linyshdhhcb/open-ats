package org.openats.modules.application.mapper;

import java.util.List;
import org.openats.modules.application.api.DraftAccess.Subject;
import org.openats.modules.application.api.DraftAccess.Transition;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.application.dto.RegisterDTO;
import org.openats.modules.application.entity.ApplicationEntity;
import org.openats.modules.application.entity.RegistrationEntity;
import org.openats.modules.application.vo.StageVisitVO;
import org.openats.modules.opening.api.ApplicationAccess.Scope;

@Mapper
public interface ApplicationMapper {
    Long opening(@Param("id") long id);
    Long interviewVersion(@Param("company") Long company, @Param("opening") Long opening, @Param("id") Long id);
    ApplicationEntity detail(@Param("scope") Scope scope, @Param("opening") long opening, @Param("id") long id);
    long count(@Param("scope") Scope scope, @Param("opening") long opening, @Param("stage") String stage);
    List<ApplicationEntity> page(@Param("scope") Scope scope, @Param("opening") long opening, @Param("stage") String stage,
                                 @Param("offset") long offset, @Param("limit") int limit);
    List<StageVisitVO> history(@Param("scope") Scope scope, @Param("id") long id);
    RegistrationEntity advanceReceipt(RegistrationEntity key);
    int advance(@Param("key") RegistrationEntity key, @Param("expected") long expected, @Param("opening") long opening);
    int finishScreening(RegistrationEntity key);
    int startInterview(@Param("key") RegistrationEntity key, @Param("reason") String reason);
    int rememberAdvance(RegistrationEntity key);
    RegistrationEntity receipt(RegistrationEntity key);
    int register(@Param("input") RegisterDTO input, @Param("key") RegistrationEntity key,
                 @Param("candidate") long candidate, @Param("resume") long resume);
    int startVisit(RegistrationEntity key);
    int remember(RegistrationEntity key);
    int waitForResponse(@Param("s") Subject subject, @Param("id") Long id);
    int finishInterview(@Param("s") Subject subject, @Param("id") Long id, @Param("at") java.time.Instant at);
    int startResponse(@Param("s") Subject subject, @Param("id") Long id, @Param("at") java.time.Instant at);
    int transition(Transition change);
    int exitVisit(Transition change);
    int enterVisit(Transition change);
}
