package org.openats.infrastructure.security.session;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.openats.common.enums.LoginDeviceEnum;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.BadCredentialsException;

class SessionInputTest {
    @Test
    void rejectsInvalidCredentialsBeforeRedisAndNeverEchoesInput() {
        var redis = mock(StringRedisTemplate.class);
        var sessions = new RedisStaffSessions(redis, "test", Duration.ofMinutes(10), () -> -1);
        assertThrows(BadCredentialsException.class, () -> sessions.authenticate(null));
        for (String token : List.of(" ", "a".repeat(63), "g".repeat(64), "b".repeat(65), "Bearer " + "c".repeat(64))) {
            var error = assertThrows(BadCredentialsException.class, () -> sessions.authenticate(token));
            assertFalse(error.getMessage().contains(token));
            sessions.logout(token);
        }
        verifyNoInteractions(redis);
    }

    @Test
    void distinguishesInfrastructureFailureFromInvalidLogin() {
        var redis = mock(StringRedisTemplate.class, invocation -> {
            throw new RedisConnectionFailureException("test Redis unavailable");
        });
        var sessions = new RedisStaffSessions(redis, "test", Duration.ofMinutes(10), () -> 90);
        String token = "d".repeat(64);
        assertThrows(RedisConnectionFailureException.class, () -> sessions.issue(1, LoginDeviceEnum.PC));
        assertThrows(RedisConnectionFailureException.class, () -> sessions.authenticate(token));
        assertThrows(RedisConnectionFailureException.class, () -> sessions.logout(token));
        assertThrows(RedisConnectionFailureException.class, () -> sessions.revokeAll(1));
    }
}
