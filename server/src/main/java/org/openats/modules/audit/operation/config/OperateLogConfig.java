package org.openats.modules.audit.operation.config;

import java.util.function.Function;
import lombok.Builder;
import lombok.Data;
import org.openats.modules.audit.operation.entity.OperateLogEntity;

/**
 * 配置
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Data
@Builder
public class OperateLogConfig {

    /**
     * 操作日志存储方法
     */
    private Function<OperateLogEntity, Boolean> saveFunction;

    /**
     * 核心线程数
     */
    private Integer corePoolSize;

    /**
     * 队列大小
     */
    private Integer queueCapacity;

}
