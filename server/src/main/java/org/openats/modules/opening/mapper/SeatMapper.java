package org.openats.modules.opening.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.opening.entity.OpeningReceiptEntity;
import org.openats.modules.opening.vo.SeatFreezeVO;
import org.openats.modules.opening.vo.SeatVO;

@Mapper
public interface SeatMapper {
    List<SeatVO> inventory(@Param("company") Long company, @Param("openings") List<Long> openings);
    List<SeatFreezeVO> history(@Param("company") Long company, @Param("opening") Long opening,
                               @Param("actors") boolean actors);
    Long lock(@Param("company") Long company, @Param("opening") Long opening, @Param("id") Long id);
    Long freeze(@Param("key") OpeningReceiptEntity key, @Param("seat") Long seat);
    int unfreeze(@Param("key") OpeningReceiptEntity key, @Param("seat") Long seat);
    int reviseSeat(@Param("seat") Long seat, @Param("version") Long version);
    int reviseOpening(@Param("opening") Long opening, @Param("version") Long version);
    int acknowledge(OpeningReceiptEntity key);
    int publish(@Param("company") Long company, @Param("opening") Long opening, @Param("period") Long period,
                @Param("fact") Long fact, @Param("recorded") java.time.Instant recorded);
}
