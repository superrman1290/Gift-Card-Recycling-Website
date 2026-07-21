package com.shouka.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.shouka.common.config.AppProperties;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Set;
import org.junit.jupiter.api.Test;

class JwtTokenServiceTest {

    private static final Instant NOW = Instant.parse("2026-07-20T07:00:00Z");

    @Test
    void issuesSignedAccessTokenWithExpectedClaims() {
        JwtTokenService service = new JwtTokenService(properties(), Clock.fixed(NOW, ZoneOffset.UTC));

        JwtTokenService.AccessToken issued = service.issue(9L, "13800138000", Set.of("USER"));
        JwtTokenService.ParsedAccessToken parsed = service.parse(issued.value());

        assertThat(parsed.userId()).isEqualTo(9L);
        assertThat(parsed.mobile()).isEqualTo("13800138000");
        assertThat(parsed.roles()).containsExactly("USER");
        assertThat(parsed.tokenId()).isEqualTo(issued.tokenId());
        assertThat(issued.expiresInSeconds()).isEqualTo(1800);
    }

    @Test
    void rejectsExpiredAccessToken() {
        JwtTokenService issuer = new JwtTokenService(properties(), Clock.fixed(NOW, ZoneOffset.UTC));
        String token = issuer.issue(9L, "13800138000", Set.of("USER")).value();
        Clock expiredClock = Clock.offset(Clock.fixed(NOW, ZoneOffset.UTC), Duration.ofMinutes(31));
        JwtTokenService parser = new JwtTokenService(properties(), expiredClock);

        assertThatThrownBy(() -> parser.parse(token))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.TOKEN_INVALID));
    }

    private AppProperties properties() {
        byte[] secret = new byte[32];
        java.util.Arrays.fill(secret, (byte) 7);
        String encodedSecret = Base64.getEncoder().encodeToString(secret);
        return new AppProperties(
                new AppProperties.Auth(encodedSecret, 30, 7, 5, "246810", 5, 15),
                new AppProperties.Crypto(encodedSecret, "v1"),
                new AppProperties.BootstrapAdmin(false, "", ""),
                new AppProperties.EnterpriseApi(300, 10, 60));
    }
}
