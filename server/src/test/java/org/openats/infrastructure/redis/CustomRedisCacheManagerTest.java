package org.openats.infrastructure.redis;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.openats.common.constant.StaffCacheConstants;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheWriter;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class CustomRedisCacheManagerTest {
    @Test
    void isolatesCachedClassNamesWithoutChangingExpiration() {
        var defaults = RedisCacheConfiguration.defaultCacheConfig();
        var manager = new CustomRedisCacheManager(mock(RedisCacheWriter.class), defaults);
        String name = StaffCacheConstants.Department.DEPARTMENT_LIST_CACHE;
        var cache = manager.createRedisCache(name, defaults).getCacheConfiguration();
        assertEquals("cache:v2:department_list_cache:", cache.getKeyPrefixFor(name));
        assertEquals(Duration.ofDays(7), cache.getTtlFunction().getTimeToLive(42L, null));

        String timed = name + "#10m";
        var shortLived = manager.createRedisCache(timed, defaults).getCacheConfiguration();
        assertEquals(cache.getKeyPrefixFor(name), shortLived.getKeyPrefixFor(timed));
        assertEquals(Duration.ofMinutes(10), shortLived.getTtlFunction().getTimeToLive(42L, null));
    }
}
