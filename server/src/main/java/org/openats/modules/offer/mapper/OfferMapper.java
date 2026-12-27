package org.openats.modules.offer.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.offer.entity.OfferEntity;

@Mapper
public interface OfferMapper {
    OfferEntity lock(@Param("id") Long id);
    OfferEntity replay(@Param("company") Long company, @Param("actor") Long actor, @Param("request") String request);
    int markIssued(@Param("r") OfferEntity row);
    int recordIssue(@Param("r") OfferEntity row, @Param("request") String request);
    int create(@Param("r") OfferEntity row, @Param("request") String request);
    int content(@Param("r") OfferEntity row);
    OfferEntity prior(@Param("company") Long company, @Param("actor") Long actor, @Param("request") String request);
    OfferEntity find(@Param("id") Long id);
    record Scope(Long company, List<Long> ids, List<Long> handlers, List<Long> departments,
                 boolean allDepartments, Long opening, String workStatus) {}
    long count(@Param("s") Scope scope);
    List<OfferEntity> page(@Param("s") Scope scope, @Param("limit") int limit, @Param("offset") long offset);
}
