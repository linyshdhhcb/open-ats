package org.openats.modules.system.health.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.common.util.PageQueryUtils;
import org.openats.modules.system.health.dto.HeartbeatRecordQueryDTO;
import org.openats.modules.system.health.mapper.HeartbeatRecordMapper;
import org.openats.modules.system.health.vo.HeartbeatRecordVO;
import org.springframework.stereotype.Service;

/**
 * 心跳记录
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Slf4j
@Service
public class HeartbeatService {

    @Resource
    private HeartbeatRecordMapper heartBeatRecordMapper;

    public ApiResponse<PageResult<HeartbeatRecordVO>> pageQuery(HeartbeatRecordQueryDTO pageParam) {
        Page pageQueryInfo = PageQueryUtils.convert2PageQuery(pageParam);
        List<HeartbeatRecordVO> recordVOList = heartBeatRecordMapper.pageQuery(pageQueryInfo,pageParam);
        PageResult<HeartbeatRecordVO> pageResult = PageQueryUtils.convert2PageResult(pageQueryInfo, recordVOList);
        return ApiResponse.ok(pageResult);
    }
}
