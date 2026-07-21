package com.shouka.quotation.infrastructure;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shouka.quotation.service.QuoteCache;
import java.time.Duration;
import java.util.Optional;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class RedisQuoteCache implements QuoteCache {

    private static final String PREFIX = "quote:card:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public RedisQuoteCache(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public Optional<CachedQuote> get(Long quoteId) {
        String key = PREFIX + quoteId;
        String json = redisTemplate.opsForValue().get(key);
        if (json == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(json, CachedQuote.class));
        } catch (JsonProcessingException exception) {
            redisTemplate.delete(key);
            return Optional.empty();
        }
    }

    @Override
    public void put(CachedQuote quote, Duration ttl) {
        if (ttl.isZero() || ttl.isNegative()) {
            return;
        }
        try {
            redisTemplate.opsForValue().set(
                    PREFIX + quote.quoteId(), objectMapper.writeValueAsString(quote), ttl);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize quote cache", exception);
        }
    }

    @Override
    public void evict(Long quoteId) {
        redisTemplate.delete(PREFIX + quoteId);
    }
}
