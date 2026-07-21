package com.shouka.enterprise;

import com.shouka.enterprise.security.EnterpriseApiReplayStore;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration
public class EnterpriseTestConfiguration {
    @Bean
    @Primary
    EnterpriseApiReplayStore inMemoryEnterpriseApiReplayStore() {
        return new EnterpriseApiReplayStore() {
            private final Map<String, Boolean> nonces = new ConcurrentHashMap<>();
            private final Map<String, AtomicLong> rates = new ConcurrentHashMap<>();

            @Override
            public boolean claimNonce(String appKey, String nonce, Duration ttl) {
                return nonces.putIfAbsent(appKey + ':' + nonce, Boolean.TRUE) == null;
            }

            @Override
            public long incrementRate(String appKey, long epochMinute, Duration ttl) {
                return rates.computeIfAbsent(appKey + ':' + epochMinute,
                        ignored -> new AtomicLong()).incrementAndGet();
            }
        };
    }
}
