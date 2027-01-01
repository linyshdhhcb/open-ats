package org.openats.modules.opening.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.opening.dto.OpeningQueryDTO;
import org.openats.modules.opening.dto.OpeningReassignDTO;
import org.openats.modules.opening.entity.OpeningReceiptEntity;
import org.openats.modules.opening.vo.OpeningVO;
import org.openats.modules.opening.vo.SeatVO;
import org.openats.modules.recruiting.api.OpeningAccess.Grant;

@Mapper
public interface OpeningMapper {
    List<OpeningVO.PublishedForm> publishedForms(@Param("company") Long company);
    boolean frozenForOffer(@Param("seat") Long seat);
    java.util.List<org.openats.modules.opening.vo.OpeningVO> reportJobs(Long actor);
    List<OpeningVO> destinations(@Param("company") Long company, @Param("source") Long source,
                                 @Param("keyword") String keyword, @Param("department") Long department);
    List<OpeningVO> selected(@Param("company") Long company, @Param("ids") List<Long> ids, @Param("lock") boolean lock);
    List<Long> lockOpenings(@Param("seats") List<Long> seats);
    List<org.openats.modules.opening.api.OfferTerms.Terms> terms(@Param("seats") List<Long> seats,
                                                             @Param("lock") boolean lock);
    List<Long> scheduledOpenings(@Param("company") Long company, @Param("actor") Long actor,
                                 @Param("assignments") List<Long> assignments, @Param("privateIds") List<Long> privateIds);
    OpeningVO find(@Param("id") Long id, @Param("lock") boolean lock);
    List<SeatVO> seats(@Param("id") Long id);
    long count(@Param("q") OpeningQueryDTO query, @Param("scope") List<Grant> scope);
    List<OpeningVO> page(@Param("q") OpeningQueryDTO query, @Param("scope") List<Grant> scope,
                         @Param("offset") long offset);
    int create(@Param("row") OpeningVO row, @Param("actor") Long actor);
    List<org.openats.modules.opening.api.OfferTerms.PriorDuty> priorDuties(@Param("company") Long company,
                                                                         @Param("ids") List<Long> ids);
    List<Long> assigned(@Param("scope") org.openats.modules.opening.api.ApplicationAccess.Scope scope,
                        @Param("opening") Long opening, @Param("type") String type, @Param("ids") List<Long> ids);
    boolean continues(@Param("company") Long company, @Param("opening") Long opening, @Param("type") String type,
                      @Param("object") Long object, @Param("assignment") Long assignment);
    List<org.openats.modules.opening.vo.OpeningPeriodVO> periods(@Param("company") Long company,
            @Param("opening") Long opening, @Param("actors") boolean actors);
    int startPeriod(@Param("id") Long id, @Param("assignment") Long assignment);
    boolean accepting(@Param("company") Long company, @Param("revision") Long revision);
    int bindFlow(@Param("id") Long id, @Param("revision") Long revision, @Param("version") Long version);
    int updateStatus(OpeningVO row);
    List<org.openats.modules.opening.vo.OpeningEventVO> timeline(@Param("id") Long id);
    List<Long> confidentialOpenings(@Param("company") Long company);
    int addSeats(@Param("id") Long id);
    int handoff(@Param("input") OpeningReassignDTO input, @Param("next") Long next, @Param("actor") Long actor);
    int changeOwner(@Param("input") OpeningReassignDTO input, @Param("next") Long next, @Param("actor") Long actor);
    int changeSeats(@Param("id") Long id);
    OpeningReceiptEntity receipt(OpeningReceiptEntity key);
    int remember(OpeningReceiptEntity key);

    int reviseOccupied(@Param("company") Long company, @Param("opening") Long opening, @Param("seat") Long seat);
    int occupy(@Param("seat") org.openats.modules.opening.api.OfferTerms.Terms seat);
    org.openats.modules.opening.api.OfferTerms.Reservation reserve(
            @Param("seat") org.openats.modules.opening.api.OfferTerms.Terms seat,
            @Param("offer") Long offerId, @Param("version") Long version);
    Long active(org.openats.modules.opening.api.OfferTerms.Claim claim);
    int release(org.openats.modules.opening.api.OfferTerms.Claim claim);
    int settle(@Param("c") org.openats.modules.opening.api.OfferTerms.Claim claim, @Param("status") String status);
}
