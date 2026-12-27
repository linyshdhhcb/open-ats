package org.openats.infrastructure.security.session;

import static java.util.concurrent.TimeUnit.MILLISECONDS;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.*;
import static org.openats.common.enums.LoginDeviceEnum.H5;
import static org.openats.common.enums.LoginDeviceEnum.PC;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openats.common.enums.LoginDeviceEnum;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.CredentialsExpiredException;

class RedisStaffSessionsTest {
    private static IsolatedRedis server;
    private static StringRedisTemplate redis;

    private final String namespace = "test:" + UUID.randomUUID();
    private final AtomicInteger idleSeconds = new AtomicInteger(-1);

    @BeforeAll
    static void startIsolatedRedis(@TempDir Path dir) throws Exception {
        server = IsolatedRedis.start(dir);
        redis = server.template();
    }

    @AfterAll
    static void stopIsolatedRedis() throws java.io.IOException {
        if (server != null) server.close();
    }

    private StaffSessions sessions() {
        return new RedisStaffSessions(redis, namespace, Duration.ofMinutes(10), idleSeconds::get);
    }

    @Test
    void exactEmployeeIdAndDeviceIsolationSurviveReplacementAndStaleLogout() {
        var sessions = sessions();
        long id = Long.MAX_VALUE;
        String old = sessions.issue(id, PC);
        String mobile = sessions.issue(id, H5);
        String other = sessions.issue(2, PC);
        String next = sessions.issue(id, PC);
        assertTrue(next.matches("[0-9a-f]{64}") && !old.equals(next));
        assertThrows(BadCredentialsException.class, () -> sessions.authenticate(old));
        sessions.logout(old);
        assertEquals(id, sessions.authenticate(next));
        assertEquals(id, sessions.authenticate(mobile));
        sessions.logout(mobile);
        sessions.logout(mobile);
        assertThrows(BadCredentialsException.class, () -> sessions.authenticate(mobile));
        assertEquals(id, sessions.authenticate(next));
        sessions.revokeAll(id);
        assertThrows(BadCredentialsException.class, () -> sessions.authenticate(next));
        assertEquals(2, sessions.authenticate(other));
    }

    @Test
    void storesOnlyDigestsAndAllKeysExpireWithoutTraffic() throws Exception {
        var sessions = new RedisStaffSessions(redis, namespace, Duration.ofSeconds(2), idleSeconds::get);
        String token = sessions.issue(3, PC);
        var keys = redis.keys(namespace + ":*");
        assertEquals(2, keys.size());
        for (String key : keys) {
            assertFalse(key.contains(token));
            assertTrue(redis.getExpire(key, MILLISECONDS) > 0);
            if (key.contains(":token:")) {
                assertFalse(redis.opsForHash().entries(key).toString().contains(token));
            } else {
                assertFalse(redis.opsForValue().get(key).contains(token));
            }
        }
        long deadline = System.nanoTime() + SECONDS.toNanos(6);
        while (redis.countExistingKeys(keys) > 0 && System.nanoTime() < deadline) Thread.sleep(40);
        assertEquals(0L, redis.countExistingKeys(keys));
        assertThrows(BadCredentialsException.class, () -> sessions.authenticate(token));
    }

    @Test
    void changingIdlePolicyAndRefreshingActivityCannotMoveAbsoluteDeadline() {
        var sessions = sessions();
        String token = sessions.issue(4, PC);
        String key = redis.keys(namespace + ":*:token:*").iterator().next();
        // Advance the Redis lifetime clock deterministically, without sleeping between requests.
        redis.expire(key, Duration.ofMinutes(6));
        assertEquals(4, sessions.authenticate(token));
        assertTrue(redis.getExpire(key, SECONDS) <= 360);
        idleSeconds.set(120);
        redis.expire(key, Duration.ofMinutes(5));
        assertEquals(4, sessions.authenticate(token));
        redis.expire(key, Duration.ofMinutes(4));
        assertEquals(4, sessions.authenticate(token));
        idleSeconds.set(30);
        redis.expire(key, Duration.ofMinutes(3));
        var error = assertThrows(CredentialsExpiredException.class, () -> sessions.authenticate(token));
        assertFalse(error.getMessage().contains(token));
        idleSeconds.set(-1);
        assertThrows(BadCredentialsException.class, () -> sessions.authenticate(token));
        assertTrue(redis.keys(namespace + ":*").isEmpty());
    }

    @Test
    void concurrentIssuanceHasOneWinnerAndRevocationRemovesEveryDevice() throws Exception {
        var sessions = sessions();
        var pool = Executors.newFixedThreadPool(8);
        var start = new CyclicBarrier(8);
        var requests = new ArrayList<Future<String>>();
        try {
            for (int i = 0; i < 8; i++) {
                requests.add(pool.submit(() -> {
                    start.await(10, SECONDS);
                    return sessions.issue(5, PC);
                }));
            }
            var tokens = new ArrayList<String>();
            for (var request : requests) tokens.add(request.get(15, SECONDS));
            int accepted = 0;
            for (String token : tokens) {
                try {
                    assertEquals(5, sessions.authenticate(token));
                    accepted++;
                } catch (BadCredentialsException expected) {
                    assertFalse(expected.getMessage().contains(token));
                }
            }
            assertEquals(1, accepted);
        } finally {
            pool.shutdownNow();
        }
        assertEquals(2, redis.keys(namespace + ":*").size());
        var active = new ArrayList<String>();
        for (LoginDeviceEnum device : LoginDeviceEnum.values()) active.add(sessions.issue(5, device));
        sessions.revokeAll(5);
        for (String token : active) assertThrows(BadCredentialsException.class, () -> sessions.authenticate(token));
        assertTrue(redis.keys(namespace + ":*").isEmpty());
    }
}
