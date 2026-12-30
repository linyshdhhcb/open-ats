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
    record ClosureRow(String type, Long id, Long version, String state, Long assignment, String action,
                      boolean finished, Long caseId, String detail) {}
    List<ClosureRow> closure(@Param("company") Long company, @Param("opening") Long opening, @Param("owner") Long owner);

    List<ApplicationEntity> commitments(@Param("company") Long company, @Param("applications") List<Long> applications);
    List<Long> pausedOpenings(@Param("company") Long company, @Param("openings") List<Long> openings);
    int handoffPauses(org.openats.modules.opening.api.OpeningDuty.Change change);
    java.util.List<String> pendingDuties(org.openats.modules.opening.api.OpeningDuty.Change change);
    Long opening(@Param("id") long id);
    List<org.openats.modules.application.api.VisitAccess.Visit> visits(@Param("company") Long company,
            @Param("ids") List<Long> ids);
    ApplicationEntity detail(@Param("scope") Scope scope, @Param("opening") long opening, @Param("id") long id);
    long count(@Param("scope") Scope scope, @Param("opening") long opening, @Param("stage") String stage);
    List<ApplicationEntity> page(@Param("scope") Scope scope, @Param("opening") long opening, @Param("stage") String stage,
                                 @Param("offset") long offset, @Param("limit") int limit);
    List<StageVisitVO> history(@Param("scope") Scope scope, @Param("id") long id);
    RegistrationEntity advanceReceipt(RegistrationEntity key);
    Long lockApplication(@Param("company") Long company, @Param("id") Long id);
    boolean otherActive(@Param("company") Long company, @Param("opening") Long opening,
                        @Param("candidate") Long candidate, @Param("id") Long id);
    Boolean withdrawalPending(@Param("company") Long company, @Param("id") Long id);
    Long pause(@Param("key") RegistrationEntity key, @Param("data") org.openats.modules.application.dto.PauseDTO data,
               @Param("items") String items);
    int finishPause(@Param("key") RegistrationEntity key, @Param("evidence") String evidence);
    List<org.openats.modules.application.vo.PauseVO> pauses(@Param("scope") Scope scope, @Param("id") Long id);
    int eliminate(RegistrationEntity key);
    int reactivate(RegistrationEntity key);
    Long reactivationVisit(@Param("key") RegistrationEntity key);
    int advance(@Param("key") RegistrationEntity key, @Param("expected") long expected, @Param("opening") long opening);
    int finishSource(RegistrationEntity key);
    List<org.openats.modules.application.entity.FlowEntity> boardFlows(@Param("scope") Scope scope,
            @Param("opening") Long opening);
    ApplicationEntity lockCurrent(@Param("scope") Scope scope, @Param("opening") Long opening, @Param("id") Long id);
    long boardCount(@Param("scope") Scope scope, @Param("opening") Long opening,
                    @Param("q") org.openats.modules.application.dto.BoardQueryDTO query,
                    @Param("dynamicEnabled") boolean dynamicEnabled);
    List<ApplicationEntity> boardPage(@Param("scope") Scope scope, @Param("opening") Long opening,
                    @Param("q") org.openats.modules.application.dto.BoardQueryDTO query,
                    @Param("dynamicEnabled") boolean dynamicEnabled, @Param("offset") long offset);
    Long startTarget(@Param("key") RegistrationEntity key, @Param("reason") String reason);
    int rememberAdvance(RegistrationEntity key);
    RegistrationEntity receipt(RegistrationEntity key);
    int register(@Param("input") RegisterDTO input, @Param("key") RegistrationEntity key,
                 @Param("candidate") long candidate, @Param("resume") long resume);
    Long startVisit(RegistrationEntity key);
    int remember(RegistrationEntity key);
    int waitForResponse(@Param("s") Subject subject, @Param("id") Long id);
    int finishInterview(@Param("s") Subject subject, @Param("id") Long id, @Param("at") java.time.Instant at);
    int startResponse(@Param("s") Subject subject, @Param("id") Long id, @Param("at") java.time.Instant at);
    int closePortal(org.openats.modules.application.api.DraftAccess.Transition change);
    int transition(Transition change);
    int exitVisit(Transition change);
    int enterVisit(Transition change);
}
