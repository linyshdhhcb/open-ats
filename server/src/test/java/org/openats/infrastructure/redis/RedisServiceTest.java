package org.openats.infrastructure.redis;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RedisServiceTest {

    @Mock ValueOperations<String, String> values;
    @Mock RedisOperations<String, String> operations;
    @InjectMocks RedisService service;
    @Captor ArgumentCaptor<RedisScript<Long>> scripts;

    @Test
    void comparesFullStoredValueUsingTheWritersTemplateAndOnlyAcceptsOneDeletion() {
        String key = "fixture:test:verification:42";
        String expected = "0042_1700000000000";
        when(values.getOperations()).thenReturn(operations);
        when(operations.execute(ArgumentMatchers.<RedisScript<Long>>any(), eq(List.of(key)), eq(expected)))
                .thenReturn(1L, 0L, null, 2L);

        assertTrue(service.consumeIfEqual(key, expected));
        assertFalse(service.consumeIfEqual(key, expected));
        assertFalse(service.consumeIfEqual(key, expected));
        assertFalse(service.consumeIfEqual(key, expected));

        verify(values, times(4)).getOperations();
        verify(operations, times(4)).execute(scripts.capture(), eq(List.of(key)), eq(expected));
        verifyNoMoreInteractions(values, operations);
        var script = scripts.getValue();
        assertEquals(Long.class, script.getResultType());
        assertEquals("""
                if redis.call('GET', KEYS[1]) == ARGV[1] then
                    return redis.call('DEL', KEYS[1])
                end
                return 0
                """, script.getScriptAsString());
        assertTrue(scripts.getAllValues().stream().allMatch(current -> current == script));
    }

    @Test
    void refusesMissingKeyOrExpectedValueBeforeRedis() {
        assertFalse(service.consumeIfEqual(null, "0042"));
        assertFalse(service.consumeIfEqual("fixture", null));
        verifyNoInteractions(values, operations);
    }
}
