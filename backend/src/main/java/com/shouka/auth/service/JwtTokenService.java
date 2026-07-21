package com.shouka.auth.service;

import com.shouka.common.config.AppProperties;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenService {

    private static final String ISSUER = "shouka-platform";

    private final SecretKey key;
    private final Clock clock;
    private final Duration accessTokenTtl;

    public JwtTokenService(AppProperties properties, Clock clock) {
        byte[] keyBytes = Decoders.BASE64.decode(properties.auth().jwtSecret());
        if (keyBytes.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET must decode to at least 32 bytes");
        }
        this.key = Keys.hmacShaKeyFor(keyBytes);
        this.clock = clock;
        this.accessTokenTtl = Duration.ofMinutes(properties.auth().accessTokenExpireMinutes());
    }

    /** Issues a signed access token containing identity hints and a unique blacklist identifier. */
    public AccessToken issue(Long userId, String mobile, Collection<String> roles) {
        Instant issuedAt = clock.instant();
        Instant expiresAt = issuedAt.plus(accessTokenTtl);
        String tokenId = UUID.randomUUID().toString();
        String value = Jwts.builder()
                .issuer(ISSUER)
                .subject(userId.toString())
                .id(tokenId)
                .claim("mobile", mobile)
                .claim("roles", List.copyOf(roles))
                .claim("type", "access")
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiresAt))
                .signWith(key)
                .compact();
        return new AccessToken(value, tokenId, expiresAt, accessTokenTtl.toSeconds());
    }

    /** Verifies an access token and returns its trusted claims or a uniform token error. */
    public ParsedAccessToken parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .clock(() -> Date.from(clock.instant()))
                    .requireIssuer(ISSUER)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            if (!"access".equals(claims.get("type", String.class))) {
                throw new BusinessException(ErrorCode.TOKEN_INVALID);
            }
            List<?> roleClaims = claims.get("roles", List.class);
            Set<String> roles = new LinkedHashSet<>();
            if (roleClaims != null) {
                roleClaims.stream().map(String::valueOf).forEach(roles::add);
            }
            return new ParsedAccessToken(
                    Long.valueOf(claims.getSubject()),
                    claims.get("mobile", String.class),
                    roles,
                    claims.getId(),
                    claims.getExpiration().toInstant());
        } catch (BusinessException exception) {
            throw exception;
        } catch (JwtException | IllegalArgumentException exception) {
            throw new BusinessException(ErrorCode.TOKEN_INVALID);
        }
    }

    public record AccessToken(String value, String tokenId, Instant expiresAt, long expiresInSeconds) {
    }

    public record ParsedAccessToken(
            Long userId,
            String mobile,
            Set<String> roles,
            String tokenId,
            Instant expiresAt) {

        public ParsedAccessToken {
            roles = Set.copyOf(roles);
        }
    }
}
