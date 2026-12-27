package org.openats.infrastructure.config;

import java.io.StringWriter;
import java.util.concurrent.TimeUnit;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.WriterAppender;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import static org.junit.jupiter.api.Assertions.*;

class AsyncConfigTest {
    @Test
    void springManagesTheNamedExecutorAndDiagnosticsExcludeArgumentsAndExceptionText() throws Exception {
        var log = (Logger) LogManager.getLogger(AsyncConfig.class);
        var output = new StringWriter();
        var appender = WriterAppender.newBuilder().setName("async-test").setTarget(output).build();
        appender.start();
        log.addAppender(appender);
        ThreadPoolTaskExecutor worker;
        try (var context = new AnnotationConfigApplicationContext(AsyncConfig.class)) {
            var executor = context.getBean("openats-async-executor", AsyncTaskExecutor.class);
            worker = assertInstanceOf(ThreadPoolTaskExecutor.class, executor);
            assertTrue(executor.submit(() -> Thread.currentThread().getName()).get(5, TimeUnit.SECONDS)
                    .startsWith("openats-async-executor"));

            var handler = context.getBean(AsyncConfigurer.class).getAsyncUncaughtExceptionHandler();
            var error = new IllegalStateException("private-text", new RuntimeException("private-cause"));
            handler.handleUncaughtException(error, AsyncConfigTest.class.getDeclaredMethod("example", String.class),
                    "private-argument");
        } finally {
            log.removeAppender(appender);
            appender.stop();
        }
        assertTrue(worker.getThreadPoolExecutor().isShutdown());
        assertTrue(output.toString().contains("AsyncConfigTest.example"));
        assertTrue(output.toString().contains("IllegalStateException"));
        assertFalse(output.toString().contains("private-"));
    }

    private void example(String input) {}
}
