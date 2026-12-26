package org.openats.modules.system.health.service;

import org.openats.modules.system.health.model.HeartbeatRecord;

/**
 * 心跳处理接口
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
public interface HeartbeatRecorder {

    /**
     * 心跳日志处理方法
     *
     * @param heartBeatRecord
     */
    void handler(HeartbeatRecord heartBeatRecord);
}
