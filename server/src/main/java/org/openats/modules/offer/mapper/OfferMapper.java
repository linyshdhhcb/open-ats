package org.openats.modules.offer.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.offer.entity.OfferEntity;

@Mapper
public interface OfferMapper {
    record ClosureRow(String type, Long id, Long version, String state, Long assignment, String action,
                      boolean finished, Long caseId, String detail) {}
    List<ClosureRow> closure(@Param("company") Long company, @Param("opening") Long opening, @Param("owner") Long owner);

    record ImpactRow(String type, Long id, Long version, String status) {}
    List<ImpactRow> impacts(@Param("company") Long company,
                                                                          @Param("application") Long application);
    record PauseItem(Long id, Long version, Long assignmentId) {}
    List<PauseItem> inspect(@Param("company") Long company, @Param("visit") Long visit, @Param("version") Long version);
    record Commitment(Long seatId, Long applicationId, Long offerId, Long occupationId, String groupCode, Long arrivalId) {}
    List<Commitment> commitments(@Param("company") Long company, @Param("seats") List<Long> seats);
    record ReleaseDuty(Long employeeId, Long assignmentId, Long departmentId) {}
    List<ReleaseDuty> pendingReleases(org.openats.modules.opening.api.OpeningDuty.Change change);
    List<String> pendingDuties(org.openats.modules.opening.api.OpeningDuty.Change change);
    OfferEntity lock(@Param("id") Long id);
    OfferEntity replay(@Param("company") Long company, @Param("actor") Long actor, @Param("request") String request);
    int markIssued(@Param("r") OfferEntity row);
    int recordIssue(@Param("r") OfferEntity row, @Param("request") String request);
    int create(@Param("r") OfferEntity row, @Param("request") String request);
    int content(@Param("r") OfferEntity row);
    OfferEntity prior(@Param("company") Long company, @Param("actor") Long actor, @Param("request") String request);
    OfferEntity find(@Param("id") Long id);
    record Scope(Long company, List<Long> ids, List<Long> handlers, List<Long> confidential,
                 List<Long> confidentialHandlers, List<Long> departments,
                 boolean allDepartments, Long opening, String workStatus) {}
    long count(@Param("s") Scope scope);
    List<OfferEntity> page(@Param("s") Scope scope, @Param("limit") int limit, @Param("offset") long offset);
}
