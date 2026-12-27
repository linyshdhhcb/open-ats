package org.openats.modules.auth.captcha.service;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.openats.common.constant.RedisKeyConstants;
import org.openats.common.enums.SystemEnvironmentEnum;
import org.openats.common.model.SystemEnvironment;
import org.openats.infrastructure.redis.RedisService;
import org.openats.modules.auth.captcha.dto.CaptchaDTO;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CaptchaServiceTest {

    @Test
    void wrongCodeAllowsRetryButExpiredOrConsumedCodeFails() {
        var redis = mock(RedisService.class);
        var captcha = new CaptchaService();
        ReflectionTestUtils.setField(captcha, "redisService", redis);
        var request = new CaptchaDTO();
        request.setCaptchaUuid("example");
        request.setCaptchaCode(" ");
        assertFalse(captcha.checkCaptcha(request).getOk());
        verifyNoInteractions(redis);

        String key = "fixture:test:captcha:example";
        when(redis.generateRedisKey(RedisKeyConstants.Support.CAPTCHA, "example")).thenReturn(key);
        when(redis.hasKey(key)).thenReturn(true, false);
        when(redis.consumeIfEqual(key, "0042")).thenReturn(true, false);
        request.setCaptchaCode("0000");
        var wrong = captcha.checkCaptcha(request);
        assertFalse(wrong.getOk());
        assertEquals("验证码错误，请输入正确的验证码", wrong.getMsg());
        request.setCaptchaCode("0042");
        assertTrue(captcha.checkCaptcha(request).getOk());
        var expired = captcha.checkCaptcha(request);
        assertFalse(expired.getOk());
        assertEquals("验证码已过期，请刷新重试", expired.getMsg());
        verify(redis).consumeIfEqual(key, "0000");
        verify(redis, times(2)).consumeIfEqual(key, "0042");
        verify(redis, times(2)).hasKey(key);
        verify(redis, never()).delete(key);
    }

    @Test
    void onlyOneConcurrentSubmissionCanSucceed() throws Exception {
        String key = "fixture:test:captcha:example";
        var request = new CaptchaDTO();
        request.setCaptchaUuid("example");
        request.setCaptchaCode("0042");
        var redis = new RedisService();
        var captcha = new CaptchaService();
        ValueOperations<String, String> values = mock();
        RedisOperations<String, String> operations = mock();
        RedisTemplate<String, Object> template = mock();
        ReflectionTestUtils.setField(redis, "redisValueOperations", values);
        ReflectionTestUtils.setField(redis, "redisTemplate", template);
        ReflectionTestUtils.setField(redis, "systemEnvironment", new SystemEnvironment(false, "fixture", SystemEnvironmentEnum.TEST));
        ReflectionTestUtils.setField(captcha, "redisService", redis);
        // 两次普通读取均可拿到旧值，原子比较删除最多成功一次。
        when(values.get(key)).thenReturn("0042");
        when(values.getOperations()).thenReturn(operations);
        var consumed = new AtomicBoolean();
        when(operations.execute(ArgumentMatchers.<RedisScript<Long>>any(), eq(List.of(key)), eq("0042")))
                .thenAnswer(call -> consumed.compareAndSet(false, true) ? 1L : 0L);

        var start = new CountDownLatch(1);
        var workers = Executors.newFixedThreadPool(2);
        try {
            var first = workers.submit(() -> { start.await(); return captcha.checkCaptcha(request).getOk(); });
            var second = workers.submit(() -> { start.await(); return captcha.checkCaptcha(request).getOk(); });
            start.countDown();
            assertNotEquals(first.get(5, TimeUnit.SECONDS), second.get(5, TimeUnit.SECONDS));
            assertTrue(consumed.get());
            assertFalse(captcha.checkCaptcha(request).getOk());
            verify(values, never()).get(key);
            verify(template, never()).delete(key);
        } finally {
            workers.shutdownNow();
        }
    }
}
