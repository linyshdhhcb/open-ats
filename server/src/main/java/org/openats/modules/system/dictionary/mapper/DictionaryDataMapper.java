package org.openats.modules.system.dictionary.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.system.dictionary.entity.DictionaryDataEntity;
import org.openats.modules.system.dictionary.vo.DictionaryDataVO;
import org.springframework.stereotype.Component;

/**
 * 字典数据表 Mapper
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

@Mapper
@Component
public interface DictionaryDataMapper extends BaseMapper<DictionaryDataEntity> {

    List<DictionaryDataVO> queryByDictId(@Param("dictId") Long dictId);

    List<DictionaryDataVO> selectByDictDataIds(@Param("dictDataIdList") Collection<Long> dictDataIds);

    DictionaryDataEntity selectByDictIdAndValue(@Param("dictId") Long dictId, @Param("dataValue") String dataValue);

    List<DictionaryDataVO> getAll();
}
