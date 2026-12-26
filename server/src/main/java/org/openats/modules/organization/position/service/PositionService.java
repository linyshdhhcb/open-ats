package org.openats.modules.organization.position.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import java.util.List;
import org.apache.commons.collections4.CollectionUtils;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.common.util.BeanCopyUtils;
import org.openats.common.util.PageQueryUtils;
import org.openats.modules.organization.position.dto.PositionCreateDTO;
import org.openats.modules.organization.position.dto.PositionQueryDTO;
import org.openats.modules.organization.position.dto.PositionUpdateDTO;
import org.openats.modules.organization.position.entity.PositionEntity;
import org.openats.modules.organization.position.mapper.PositionMapper;
import org.openats.modules.organization.position.vo.PositionVO;
import org.springframework.stereotype.Service;

/**
 * 职务表 Service
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

@Service
public class PositionService {

    @Resource
    private PositionMapper positionMapper;

    /**
     * 分页查询
     *
     * @param queryForm
     * @return
     */
    public PageResult<PositionVO> queryPage(PositionQueryDTO queryForm) {
        queryForm.setDeletedFlag(Boolean.FALSE);
        Page<?> page = PageQueryUtils.convert2PageQuery(queryForm);
        List<PositionVO> list = positionMapper.queryPage(page, queryForm);
        PageResult<PositionVO> pageResult = PageQueryUtils.convert2PageResult(page, list);
        return pageResult;
    }

    /**
     * 添加
     */
    public ApiResponse<String> add(PositionCreateDTO addForm) {
        PositionEntity positionEntity = BeanCopyUtils.copy(addForm, PositionEntity.class);
        positionMapper.insert(positionEntity);
        return ApiResponse.ok();
    }

    /**
     * 更新
     *
     * @param updateForm
     * @return
     */
    public ApiResponse<String> update(PositionUpdateDTO updateForm) {
        PositionEntity positionEntity = BeanCopyUtils.copy(updateForm, PositionEntity.class);
        positionMapper.updateById(positionEntity);
        return ApiResponse.ok();
    }

    /**
     * 批量删除
     *
     * @param idList
     * @return
     */
    public ApiResponse<String> batchDelete(List<Long> idList) {
        if (CollectionUtils.isEmpty(idList)){
            return ApiResponse.ok();
        }

        positionMapper.deleteBatchIds(idList);
        return ApiResponse.ok();
    }

    /**
     * 单个删除
     */
    public ApiResponse<String> delete(Long positionId) {
        if (null == positionId){
            return ApiResponse.ok();
        }

        positionMapper.deleteById(positionId);
        return ApiResponse.ok();
    }

    /**
     * 分页查询
     *
     * @return
     */
    public List<PositionVO> queryList() {
        List<PositionVO> list = positionMapper.queryList(Boolean.FALSE);
        return list;
    }
}
