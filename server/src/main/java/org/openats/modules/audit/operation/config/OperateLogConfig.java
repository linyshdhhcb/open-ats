package org.openats.modules.audit.operation.config;

import java.util.Objects;
import java.util.function.Consumer;
import lombok.Builder;
import org.openats.modules.audit.operation.entity.OperateLogEntity;

/**
 * 审计队列与日志保存方式
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Builder
public record OperateLogConfig(int corePoolSize, int queueCapacity, Consumer<OperateLogEntity> saveFunction) {
    public OperateLogConfig {
        if (corePoolSize < 1 || queueCapacity < 0) {
            throw new IllegalArgumentException("审计线程数必须为正数，队列容量不能为负数");
        }
        Objects.requireNonNull(saveFunction, "saveFunction");
    }
}
