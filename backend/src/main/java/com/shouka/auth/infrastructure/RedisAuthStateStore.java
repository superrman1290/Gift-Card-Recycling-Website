package com.shouka.auth.infrastructure;

import com.shouka.auth.service.AuthStateStore;
import java.time.Duration;
import java.util.List;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

@Component
public class RedisAuthStateStore implements AuthStateStore {

    private static final String SMS_PREFIX = "auth:sms:register:";
    private static final String LOGIN_FAILURE_PREFIX = "auth:login:failure:";
    private static final String BLACKLIST_PREFIX = "auth:token:blacklist:";
    private static final DefaultRedisScript<Long> CONSUME_CODE_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] "
                    + "then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);

    private final StringRedisTemplate redisTemplate;

    public RedisAuthStateStore(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void saveRegistrationCode(String mobile, String code, Duration ttl) {
        redisTemplate.opsForValue().set(SMS_PREFIX + mobile, code, ttl);
    }

    @Override
    public boolean consumeRegistrationCode(String mobile, String code) {
        Long result = redisTemplate.execute(CONSUME_CODE_SCRIPT, List.of(SMS_PREFIX + mobile), code);
        return result != null && result == 1L;
    }

    @Override
    public boolean isLoginBlocked(String mobile, int maxFailures) {
        String value = redisTemplate.opsForValue().get(LOGIN_FAILURE_PREFIX + mobile);
        if (value == null) {
            return false;
        }
        try {
            return Long.parseLong(value) >= maxFailures;
        } catch (NumberFormatException exception) {
            redisTemplate.delete(LOGIN_FAILURE_PREFIX + mobile);
            return false;
        }
    }

    @Override
    public long recordLoginFailure(String mobile, Duration ttl) {
        String key = LOGIN_FAILURE_PREFIX + mobile;
        Long failures = redisTemplate.opsForValue().increment(key);
        if (failures != null && failures == 1L) {
            redisTemplate.expire(key, ttl);
        }
        return failures == null ? 0L : failures;
    }

    @Override
    public void clearLoginFailures(String mobile) {
        redisTemplate.delete(LOGIN_FAILURE_PREFIX + mobile);
    }

    @Override
    public void blacklistAccessToken(String tokenId, Duration ttl) {
        if (!ttl.isNegative() && !ttl.isZero()) {
            redisTemplate.opsForValue().set(BLACKLIST_PREFIX + tokenId, "1", ttl);
        }
    }

    @Override
    public boolean isAccessTokenBlacklisted(String tokenId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(BLACKLIST_PREFIX + tokenId));
    }
}
