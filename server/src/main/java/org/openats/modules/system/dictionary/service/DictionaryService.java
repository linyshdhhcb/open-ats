package org.openats.modules.system.dictionary.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.commons.collections4.CollectionUtils;
import org.openats.common.constant.CacheKeyConstants;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.common.util.BeanCopyUtils;
import org.openats.common.util.PageQueryUtils;
import org.openats.common.util.TextUtils;
import org.openats.modules.system.dictionary.cache.DictionaryCache;
import org.openats.modules.system.dictionary.dto.DictionaryCreateDTO;
import org.openats.modules.system.dictionary.dto.DictionaryDataCreateDTO;
import org.openats.modules.system.dictionary.dto.DictionaryDataUpdateDTO;
import org.openats.modules.system.dictionary.dto.DictionaryQueryDTO;
import org.openats.modules.system.dictionary.dto.DictionaryUpdateDTO;
import org.openats.modules.system.dictionary.entity.DictionaryDataEntity;
import org.openats.modules.system.dictionary.entity.DictionaryEntity;
import org.openats.modules.system.dictionary.mapper.DictionaryDataMapper;
import org.openats.modules.system.dictionary.mapper.DictionaryMapper;
import org.openats.modules.system.dictionary.vo.DictionaryDataVO;
import org.openats.modules.system.dictionary.vo.DictionaryVO;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;

/**
 * 数据字典 Service
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

@Service
public class DictionaryService {

    @Resource
    private DictionaryMapper dictMapper;

    @Resource
    private DictionaryDataMapper dictDataMapper;

    @Resource
    private CacheManager cacheManager;

    @Resource
    private DictionaryCache dictionaryCache;

    /**
     * 获取全部数据
     */
    public List<DictionaryDataVO> getAll() {
        return dictDataMapper.getAll();
    }

    /**
     * 获取所有字典
     */
    public List<DictionaryVO> getAllDict() {
        List<DictionaryEntity> dictEntityList = dictMapper.selectList(null).stream().filter(e -> !e.getDisabledFlag()).collect(Collectors.toList());
        return BeanCopyUtils.copyList(dictEntityList, DictionaryVO.class);
    }

    /**
     * 分页查询
     */
    public PageResult<DictionaryVO> queryPage(DictionaryQueryDTO queryForm) {
        Page<?> page = PageQueryUtils.convert2PageQuery(queryForm);
        List<DictionaryVO> list = dictMapper.queryPage(page, queryForm);
        return PageQueryUtils.convert2PageResult(page, list);
    }

    /**
     * 添加
     */
    public synchronized ApiResponse<String> add(DictionaryCreateDTO addForm) {
        DictionaryEntity existDictCode = dictMapper.selectByCode(addForm.getDictCode());
        if (null != existDictCode) {
            return ApiResponse.userErrorParam("数据字典编码已经存在！");
        }

        DictionaryEntity dictEntity = BeanCopyUtils.copy(addForm, DictionaryEntity.class);
        dictMapper.insert(dictEntity);
        return ApiResponse.ok();
    }

    /**
     * 禁用  启用
     */
    public ApiResponse<String> updateDisabled(Long dictId) {
        DictionaryEntity dictEntity = dictMapper.selectById(dictId);
        if (dictEntity == null) {
            return ApiResponse.userErrorParam("数据不存在");
        }

        dictEntity.setDisabledFlag(!dictEntity.getDisabledFlag());
        dictMapper.updateById(dictEntity);
        return ApiResponse.ok();
    }

    /**
     * 更新
     */
    @CacheEvict(CacheKeyConstants.Dict.DICT_DATA)
    public synchronized ApiResponse<String> update(DictionaryUpdateDTO updateForm) {
        DictionaryEntity existDictCode = dictMapper.selectByCode(updateForm.getDictCode());
        if (null != existDictCode && !existDictCode.getDictId().equals(updateForm.getDictId())) {
            return ApiResponse.userErrorParam("数据字典编码已经存在！");
        }

        DictionaryEntity dictEntity = BeanCopyUtils.copy(updateForm, DictionaryEntity.class);
        dictMapper.updateById(dictEntity);
        return ApiResponse.ok();
    }

    /**
     * 批量删除
     */
    @CacheEvict(CacheKeyConstants.Dict.DICT_DATA)
    public synchronized ApiResponse<String> batchDelete(List<Long> idList) {
        if (CollectionUtils.isEmpty(idList)) {
            return ApiResponse.ok();
        }

        dictMapper.deleteBatchIds(idList);
        return ApiResponse.ok();
    }

    /**
     * 单个删除
     */
    @CacheEvict(CacheKeyConstants.Dict.DICT_DATA)
    public synchronized ApiResponse<String> delete(Long dictId) {
        if (null == dictId) {
            return ApiResponse.ok();
        }

        dictMapper.deleteById(dictId);
        return ApiResponse.ok();
    }

    // -------------- 字典数据 --------------------

    /**
     * 分页查询
     */
    public List<DictionaryDataVO> queryDictData(Long dictId) {
        return dictDataMapper.queryByDictId(dictId);
    }

    /**
     * 获取字典
     */

    public DictionaryDataVO getDictData(String dictCode, String dataValue) {
        return dictionaryCache.getDictData(dictCode, dataValue);
    }

    /**
     * 获取字典Label
     */
    public String getDictDataLabel(String dictCode, String dataValue) {
        DictionaryDataVO dictData = getDictData(dictCode, dataValue);
        return dictData == null ? "" : dictData.getDataLabel();
    }

    /**
     * 添加
     */
    public synchronized ApiResponse<String> addDictData(DictionaryDataCreateDTO addForm) {

        addForm.setDataValue(TextUtils.trim(addForm.getDataValue()));

        DictionaryEntity dictEntity = dictMapper.selectById(addForm.getDictId());
        if (null == dictEntity) {
            return ApiResponse.userErrorParam("数据字典不存在");
        }

        DictionaryDataEntity existData = dictDataMapper.selectByDictIdAndValue(addForm.getDictId(), addForm.getDataValue());
        if (null != existData) {
            return ApiResponse.userErrorParam("已存在相同value的数据");
        }

        DictionaryDataEntity dictDataEntity = BeanCopyUtils.copy(addForm, DictionaryDataEntity.class);
        dictDataMapper.insert(dictDataEntity);
        return ApiResponse.ok();
    }

    /**
     * 更新
     */
    @CacheEvict(value = CacheKeyConstants.Dict.DICT_DATA, key = "#updateForm.dictCode + '_' + #updateForm.dataValue")
    public synchronized ApiResponse<String> updateDictData(DictionaryDataUpdateDTO updateForm) {

        updateForm.setDataValue(TextUtils.trim(updateForm.getDataValue()));

        DictionaryEntity dictEntity = dictMapper.selectById(updateForm.getDictId());
        if (null == dictEntity) {
            return ApiResponse.userErrorParam("数据字典不存在");
        }

        DictionaryDataEntity existData = dictDataMapper.selectByDictIdAndValue(updateForm.getDictId(), updateForm.getDataValue());
        if (null != existData && !existData.getDictDataId().equals(updateForm.getDictDataId())) {
            return ApiResponse.userErrorParam("已存在相同value的数据");
        }

        DictionaryDataEntity dictDataEntity = BeanCopyUtils.copy(updateForm, DictionaryDataEntity.class);
        dictDataMapper.updateById(dictDataEntity);
        return ApiResponse.ok();
    }

    /**
     * 批量删除
     */
    public synchronized ApiResponse<String> batchDeleteDictData(List<Long> idList) {
        if (CollectionUtils.isEmpty(idList)) {
            return ApiResponse.ok();
        }
        // 清除缓存
        clearDictDataCache(idList);
        // 删除
        dictDataMapper.deleteBatchIds(idList);
        return ApiResponse.ok();
    }

    /**
     * 单个删除
     */
    public synchronized ApiResponse<String> deleteDictData(Long dictDataId) {
        if (null == dictDataId) {
            return ApiResponse.ok();
        }
        // 清除缓存
        clearDictDataCache(Collections.singletonList(dictDataId));
        // 删除
        dictDataMapper.deleteById(dictDataId);
        return ApiResponse.ok();
    }

    /**
     * 清空字典数据缓存
     */
    private void clearDictDataCache(List<Long> idList) {
        List<DictionaryDataVO> dictDataList = dictDataMapper.selectByDictDataIds(idList);
        Cache cache = cacheManager.getCache(CacheKeyConstants.Dict.DICT_DATA);
        if (cache == null) {
            return;
        }

        for (DictionaryDataVO dictDataVO : dictDataList) {
            cache.evict(dictDataVO.getDictCode() + "_" + dictDataVO.getDataValue());
        }
    }

    /**
     * 更新启用/禁用
     */
    public synchronized ApiResponse<String> updateDictDataDisabled(Long dictDataId) {
        DictionaryDataEntity dictDataEntity = dictDataMapper.selectById(dictDataId);
        if (dictDataEntity == null) {
            return ApiResponse.userErrorParam("数据不存在");
        }

        dictDataEntity.setDisabledFlag(!dictDataEntity.getDisabledFlag());
        dictDataMapper.updateById(dictDataEntity);
        return ApiResponse.ok();
    }

}
