package org.openats.infrastructure.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * 异步调用线程配置
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Slf4j
@Configuration(proxyBeanMethods = false)
public class AsyncConfig implements AsyncConfigurer {

    public static final String ASYNC_EXECUTOR_THREAD_NAME = "openats-async-executor";

    @Bean(name = ASYNC_EXECUTOR_THREAD_NAME)
    public AsyncTaskExecutor executor() {
        int threads = Math.max(1, Runtime.getRuntime().availableProcessors() - 1);
        var executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(threads);
        executor.setMaxPoolSize(threads);
        executor.setThreadNamePrefix(ASYNC_EXECUTOR_THREAD_NAME);
        // Spring initializes and shuts down this bean.
        return executor;
    }

    @Override
    public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
        return (error, method, arguments) -> log.error("异步任务 {}.{} 失败，异常类型 {}",
                method.getDeclaringClass().getSimpleName(), method.getName(), error.getClass().getSimpleName());
    }
}
