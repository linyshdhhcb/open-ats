package org.openats.infrastructure.security.session;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.IntSupplier;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.openats.common.enums.LoginDeviceEnum;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.CredentialsExpiredException;

/**
 * 单机 Redis。每个员工的每种设备独占一个索引，索引与会话使用相同的绝对有效期。
 * Lua 保证替换、校验和撤销不会交叉执行。Redis 和日志均不保存原始令牌。
 */
@Slf4j
public final class RedisStaffSessions implements StaffSessions {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern FORMAT = Pattern.compile("[0-9a-f]{64}");

    private static final RedisScript<Long> ISSUE = RedisScript.of("""
            local session, slot = KEYS[1], KEYS[2]
            local prefix, digest, employee, lifetime = ARGV[1], ARGV[2], ARGV[3], ARGV[4]
            if redis.call('EXISTS', session) == 1 then return 0 end
            local old = redis.call('GET', slot)
            if old then redis.call('DEL', prefix .. old) end
            redis.call('HMSET', session, 'employee', employee, 'slot', slot, 'last', lifetime)
            redis.call('PEXPIRE', session, lifetime)
            redis.call('SET', slot, digest, 'PX', lifetime)
            return 1
            """, Long.class);

    // last 记录上一次活动时的剩余毫秒数。只更新该字段，不延长绝对期限。
    private static final RedisScript<String> CHECK = RedisScript.of("""
            local session = KEYS[1]
            local remaining = redis.call('PTTL', session)
            if remaining <= 0 then return 'invalid' end
            local employee, slot, last = unpack(redis.call('HMGET', session, 'employee', 'slot', 'last'))
            if not slot or redis.call('GET', slot) ~= ARGV[1] then return 'invalid' end
            local logout = ARGV[2] == 'logout'
            local idle = tonumber(ARGV[3])
            if logout or (idle > 0 and tonumber(last) - remaining >= idle) then
                redis.call('DEL', slot, session)
                if logout then return 'invalid' end
                return 'expired'
            end
            redis.call('HSET', session, 'last', remaining)
            return employee
            """, String.class);

    private static final RedisScript<Long> REVOKE = RedisScript.of("""
            for _, slot in ipairs(KEYS) do
                local digest = redis.call('GET', slot)
                if digest then redis.call('DEL', slot, ARGV[1] .. digest) end
            end
            return 1
            """, Long.class);

    private final StringRedisTemplate redis;
    private final String sessionPrefix;
    private final String devicePrefix;
    private final String lifetimeMillis;
    private final IntSupplier idleSeconds;
    // 单进程补偿。仅记录待撤销的员工 ID，不保留凭据或授权。
    private final ConcurrentHashMap<Long, Boolean> pendingRevocations = new ConcurrentHashMap<>();
    private final AtomicLong completedRevocations = new AtomicLong();

    public RedisStaffSessions(StringRedisTemplate redis, String namespace, Duration lifetime, IntSupplier idleSeconds) {
        this.redis = Objects.requireNonNull(redis);
        this.idleSeconds = Objects.requireNonNull(idleSeconds);
        if (namespace == null || namespace.isBlank() || lifetime.toMillis() <= 0) {
            throw new IllegalArgumentException("会话命名空间和有效期必须配置");
        }
        String prefix = namespace + ":staff-session:v1:";
        sessionPrefix = prefix + "token:";
        devicePrefix = prefix + "device:";
        lifetimeMillis = Long.toString(lifetime.toMillis());
    }

    @Override
    public String issue(long employeeId, LoginDeviceEnum device) {
        completeRevocation(employeeId, true);
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = HexFormat.of().formatHex(bytes);
        String digest = digest(token);
        List<String> keys = List.of(sessionPrefix + digest, slot(employeeId, device));
        requireSuccess(redis.execute(ISSUE, keys, sessionPrefix, digest, Long.toString(employeeId), lifetimeMillis));
        return token;
    }

    @Override
    public long authenticate(String token) {
        if (token == null || !FORMAT.matcher(token).matches()) {
            throw new BadCredentialsException("登录会话无效");
        }
        long before = completedRevocations.get();
        long idleMillis = idleSeconds.getAsInt() * 1000L;
        long employeeId = checkSession(token, idleMillis);
        // 另一请求可能刚在 Redis 校验与本地检查之间完成补偿。仅在重叠时复验。
        return before == completedRevocations.get() ? employeeId : checkSession(token, idleMillis);
    }

    private long checkSession(String token, long idleMillis) {
        String result = check(token, "authenticate", idleMillis);
        long employeeId = switch (result) {
            case "invalid" -> throw new BadCredentialsException("登录会话无效");
            case "expired" -> throw new CredentialsExpiredException("登录会话空闲超时");
            default -> Long.parseLong(result);
        };
        if (pendingRevocations.containsKey(employeeId)) {
            completeRevocation(employeeId, true);
            throw new BadCredentialsException("登录会话无效");
        }
        return employeeId;
    }

    @Override
    public void logout(String token) {
        if (token != null && FORMAT.matcher(token).matches()) {
            check(token, "logout", 0);
        }
    }

    @Override
    public void revokeAll(long employeeId) {
        if (employeeId <= 0) throw new IllegalArgumentException("员工 ID 无效");
        pendingRevocations.put(employeeId, Boolean.TRUE);
        completeRevocation(employeeId, false);
    }

    private void completeRevocation(long employeeId, boolean retry) {
        if (!pendingRevocations.containsKey(employeeId)) return;
        // 同一员工仅一个调用执行撤销，失败保留标记。后续重试必须先于新会话签发。
        pendingRevocations.computeIfPresent(employeeId, (id, pending) -> {
            List<String> keys = Arrays.stream(LoginDeviceEnum.values()).map(device -> slot(id, device)).toList();
            try {
                requireSuccess(redis.execute(REVOKE, keys, sessionPrefix));
            } catch (RuntimeException failure) {
                log.error("员工会话撤销待重试，员工 ID {}，异常类型 {}", id, failure.getClass().getSimpleName());
                throw failure;
            }
            completedRevocations.incrementAndGet();
            if (retry) log.info("员工会话补偿撤销成功，员工 ID {}", id);
            return null;
        });
    }

    private String check(String token, String action, long idleMillis) {
        String digest = digest(token);
        String result = redis.execute(CHECK, List.of(sessionPrefix + digest), digest, action, Long.toString(idleMillis));
        if (result == null) throw new IllegalStateException("会话校验未完成");
        return result;
    }

    private String slot(long employeeId, LoginDeviceEnum device) {
        if (employeeId <= 0) throw new IllegalArgumentException("员工 ID 无效");
        return devicePrefix + employeeId + ":" + device.getValue();
    }

    private static void requireSuccess(Long result) {
        if (!Long.valueOf(1).equals(result)) throw new IllegalStateException("会话写入未完成");
    }

    private static String digest(String token) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
