package org.openats.modules.opening.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.opening.entity.OpeningReceiptEntity;
import org.openats.modules.opening.vo.DispositionVO;

@Mapper
public interface ClosureMapper {
    List<DispositionVO> rows(@Param("company") Long company, @Param("opening") Long opening,
                             @Param("lock") boolean lock);
    int finish(OpeningReceiptEntity key);
    Long reopen(OpeningReceiptEntity key);
    int change(OpeningReceiptEntity key);
    int insert(@Param("k") OpeningReceiptEntity key, @Param("row") DispositionVO row);
    int decide(@Param("k") OpeningReceiptEntity key, @Param("row") DispositionVO row);
}
