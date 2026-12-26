package org.openats.modules.system.health.config;

import jakarta.annotation.Resource;
import org.openats.modules.system.health.scheduler.HeartbeatScheduler;
import org.openats.modules.system.health.service.HeartbeatRecorder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 心跳配置
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Configuration
public class HeartbeatConfig {

    /**
     * 间隔时间
     */
    @Value("${heart-beat.interval-seconds}")
    private Long intervalSeconds;

    @Resource
    private HeartbeatRecorder heartBeatRecordHandler;

    @Bean
    public HeartbeatScheduler heartBeatManager() {
        return new HeartbeatScheduler(intervalSeconds * 1000L, heartBeatRecordHandler);
    }

}
