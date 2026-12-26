package org.openats.modules.system.health.handler;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.openats.common.util.BeanCopyUtils;
import org.openats.modules.system.health.entity.HeartbeatRecordEntity;
import org.openats.modules.system.health.mapper.HeartbeatRecordMapper;
import org.openats.modules.system.health.model.HeartbeatRecord;
import org.openats.modules.system.health.service.HeartbeatRecorder;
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
public class HeartbeatRecordHandler implements HeartbeatRecorder {

    @Resource
    private HeartbeatRecordMapper heartBeatRecordMapper;

    /**
     * 心跳日志处理方法
     * @param heartBeatRecord
     */
    @Override
    public void handler(HeartbeatRecord heartBeatRecord) {
        HeartbeatRecordEntity heartBeatRecordEntity = BeanCopyUtils.copy(heartBeatRecord, HeartbeatRecordEntity.class);
        HeartbeatRecordEntity heartBeatRecordOld = heartBeatRecordMapper.query(heartBeatRecordEntity);
        if (heartBeatRecordOld == null) {
            heartBeatRecordMapper.insert(heartBeatRecordEntity);
        } else {
            heartBeatRecordMapper.updateHeartBeatTimeById(heartBeatRecordOld.getHeartBeatRecordId(), heartBeatRecordEntity.getHeartBeatTime());
        }
    }

}
