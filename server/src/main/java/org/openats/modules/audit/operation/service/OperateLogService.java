package org.openats.modules.audit.operation.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import java.util.List;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.common.util.BeanCopyUtils;
import org.openats.common.util.PageQueryUtils;
import org.openats.modules.audit.operation.dto.OperateLogQueryDTO;
import org.openats.modules.audit.operation.entity.OperateLogEntity;
import org.openats.modules.audit.operation.mapper.OperateLogMapper;
import org.openats.modules.audit.operation.vo.OperateLogVO;
import org.springframework.stereotype.Service;

/**
 *  操作日志
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Service
public class OperateLogService {

    @Resource
    private OperateLogMapper operateLogMapper;

    /**
     * 
     * @description 分页查询
     */
    public ApiResponse<PageResult<OperateLogVO>> queryByPage(OperateLogQueryDTO queryForm) {
        Page page = PageQueryUtils.convert2PageQuery(queryForm);
        List<OperateLogEntity> logEntityList = operateLogMapper.queryByPage(page, queryForm);
        PageResult<OperateLogVO> pageResult = PageQueryUtils.convert2PageResult(page, logEntityList, OperateLogVO.class);
        return ApiResponse.ok(pageResult);
    }

    /**
     * 查询详情
     * @param operateLogId
     * @return
     */
    public ApiResponse<OperateLogVO> detail(Long operateLogId) {
        OperateLogEntity operateLogEntity = operateLogMapper.selectById(operateLogId);
        if(operateLogEntity == null){
            return ApiResponse.error(UserErrorCodeEnum.DATA_NOT_EXIST);
        }
        OperateLogVO operateLogVO = BeanCopyUtils.copy(operateLogEntity, OperateLogVO.class);
        return ApiResponse.ok(operateLogVO);
    }
}
