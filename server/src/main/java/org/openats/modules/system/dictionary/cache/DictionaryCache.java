package org.openats.modules.system.dictionary.cache;

import jakarta.annotation.Resource;
import org.openats.common.constant.CacheKeyConstants;
import org.openats.common.util.BeanCopyUtils;
import org.openats.modules.system.dictionary.entity.DictionaryDataEntity;
import org.openats.modules.system.dictionary.entity.DictionaryEntity;
import org.openats.modules.system.dictionary.mapper.DictionaryDataMapper;
import org.openats.modules.system.dictionary.mapper.DictionaryMapper;
import org.openats.modules.system.dictionary.vo.DictionaryDataVO;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

/**
 * 字典数据缓存
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

@Service
public class DictionaryCache {

    @Resource
    private DictionaryMapper dictMapper;

    @Resource
    private DictionaryDataMapper dictDataMapper;

    /**
     * 获取字典
     */
    @Cacheable(value = CacheKeyConstants.Dict.DICT_DATA, key = "#dictCode + '_' + #dataValue")
    public DictionaryDataVO getDictData(String dictCode, String dataValue) {
        DictionaryEntity dictEntity = dictMapper.selectByCode(dictCode);
        if (dictEntity == null) {
            return null;
        }

        DictionaryDataEntity dictDataEntity = dictDataMapper.selectByDictIdAndValue(dictEntity.getDictId(), dataValue);
        return BeanCopyUtils.copy(dictDataEntity, DictionaryDataVO.class);
    }

}
