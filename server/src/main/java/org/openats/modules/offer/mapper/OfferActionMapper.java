package org.openats.modules.offer.mapper;

import java.time.LocalDate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.offer.entity.OfferActionEntity;
import org.openats.modules.offer.dto.OfferRespondOfflineDTO;

@Mapper
public interface OfferActionMapper {
    OfferActionEntity prior(OfferActionEntity key);
    int record(OfferActionEntity key);
    int change(@Param("k") OfferActionEntity key, @Param("status") String status);
    Long issued(Long application);
    String onlineDecision(Long offer, Long access);
    int respond(@Param("k") OfferActionEntity key, @Param("decision") String decision,
                @Param("at") java.time.Instant at, @Param("access") Long access);
    int onboard(@Param("id") Long id, @Param("planned") LocalDate date);
    int reassign(@Param("k") OfferActionEntity key, @Param("employee") Long employee);
    int release(OfferActionEntity key);
    int arrive(@Param("k") OfferActionEntity key, @Param("date") LocalDate date);
}
