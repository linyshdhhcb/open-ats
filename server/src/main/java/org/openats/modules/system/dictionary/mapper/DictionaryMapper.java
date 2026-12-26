package org.openats.modules.system.dictionary.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.system.dictionary.dto.DictionaryQueryDTO;
import org.openats.modules.system.dictionary.entity.DictionaryEntity;
import org.openats.modules.system.dictionary.vo.DictionaryVO;
import org.springframework.stereotype.Component;

/**
 * 数据字典 Mapper
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

@Mapper
@Component
public interface DictionaryMapper extends BaseMapper<DictionaryEntity> {

    /**
     * 分页 查询
     */
    List<DictionaryVO> queryPage(Page page, @Param("queryForm") DictionaryQueryDTO queryForm);

    /**
     * 根据 dictCode 去查询
     */
    DictionaryEntity selectByCode(@Param("code") String code);

}
