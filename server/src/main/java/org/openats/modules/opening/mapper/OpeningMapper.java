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
    List<org.openats.modules.opening.api.OfferTerms.Terms> terms(@Param("seats") List<Long> seats,
                                                             @Param("lock") boolean lock);
    List<Long> scheduledOpenings(@Param("company") Long company, @Param("actor") Long actor,
                                 @Param("assignments") List<Long> assignments);
    OpeningVO find(@Param("id") Long id, @Param("lock") boolean lock);
    List<SeatVO> seats(@Param("id") Long id);
    long count(@Param("q") OpeningQueryDTO query, @Param("scope") List<Grant> scope);
    List<OpeningVO> page(@Param("q") OpeningQueryDTO query, @Param("scope") List<Grant> scope,
                         @Param("offset") long offset);
    int create(@Param("row") OpeningVO row, @Param("actor") Long actor);
    int addSeats(@Param("id") Long id);
    int handoff(@Param("input") OpeningReassignDTO input, @Param("next") Long next, @Param("actor") Long actor);
    int changeOwner(@Param("input") OpeningReassignDTO input, @Param("next") Long next);
    int changeSeats(@Param("id") Long id);
    OpeningReceiptEntity receipt(OpeningReceiptEntity key);
    int remember(OpeningReceiptEntity key);

    int occupy(@Param("seat") org.openats.modules.opening.api.OfferTerms.Terms seat);
    org.openats.modules.opening.api.OfferTerms.Reservation reserve(
            @Param("seat") org.openats.modules.opening.api.OfferTerms.Terms seat,
            @Param("offer") Long offerId, @Param("version") Long version);
    Long active(org.openats.modules.opening.api.OfferTerms.Claim claim);
    int release(org.openats.modules.opening.api.OfferTerms.Claim claim);
    int settle(@Param("c") org.openats.modules.opening.api.OfferTerms.Claim claim, @Param("status") String status);
}
