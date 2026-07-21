package com.shouka.auth.service;

import com.shouka.auth.dto.AuthDtos.AuthUserResponse;
import com.shouka.auth.dto.AuthDtos.LoginRequest;
import com.shouka.auth.dto.AuthDtos.RegisterRequest;
import com.shouka.auth.dto.AuthDtos.SmsCodeResponse;
import com.shouka.auth.dto.AuthDtos.TokenPairResponse;
import com.shouka.auth.model.RefreshTokenEntity;
import com.shouka.auth.repository.RefreshTokenRepository;
import com.shouka.common.config.AppProperties;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.common.security.AuthenticatedUser;
import com.shouka.common.util.Hashes;
import com.shouka.common.util.Masking;
import com.shouka.enterprise.dto.EnterpriseDtos.EnterpriseRegisterRequest;
import com.shouka.enterprise.service.EnterpriseProvisioningService;
import com.shouka.user.model.SysUserEntity;
import com.shouka.user.repository.UserRepository;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Set;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthApplicationService {

    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);

    private final AppProperties properties;
    private final AuthStateStore authStateStore;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtTokenService tokenService;
    private final PasswordEncoder passwordEncoder;
    private final EnterpriseProvisioningService enterpriseProvisioningService;
    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();

    @Autowired
    public AuthApplicationService(
            AppProperties properties,
            AuthStateStore authStateStore,
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            JwtTokenService tokenService,
            PasswordEncoder passwordEncoder,
            EnterpriseProvisioningService enterpriseProvisioningService,
            Clock clock) {
        this.properties = properties;
        this.authStateStore = authStateStore;
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.tokenService = tokenService;
        this.passwordEncoder = passwordEncoder;
        this.enterpriseProvisioningService = enterpriseProvisioningService;
        this.clock = clock;
    }

    AuthApplicationService(
            AppProperties properties,
            AuthStateStore authStateStore,
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            JwtTokenService tokenService,
            PasswordEncoder passwordEncoder,
            Clock clock) {
        this(properties, authStateStore, userRepository, refreshTokenRepository,
                tokenService, passwordEncoder, null, clock);
    }

    /** Registers an enterprise administrator and creates a pending enterprise certification. */
    @Transactional
    public TokenPairResponse registerEnterprise(EnterpriseRegisterRequest request) {
        if (userRepository.findByMobile(request.mobile()).isPresent()) {
            throw new BusinessException(ErrorCode.MOBILE_ALREADY_REGISTERED);
        }
        if (!authStateStore.consumeRegistrationCode(request.mobile(), request.smsCode())) {
            throw new BusinessException(ErrorCode.INVALID_SMS_CODE);
        }
        String nickname = request.nickname() == null || request.nickname().isBlank()
                ? request.contactName().trim() : request.nickname().trim();
        try {
            SysUserEntity user = userRepository.createUser(
                    request.mobile(), nickname, passwordEncoder.encode(request.password()), now());
            userRepository.assignRole(user.getId(), "ENTERPRISE_ADMIN");
            if (enterpriseProvisioningService == null) {
                throw new IllegalStateException("Enterprise provisioning is unavailable");
            }
            enterpriseProvisioningService.createPending(user.getId(), request);
            return issueTokenPair(user, Set.of("ENTERPRISE_ADMIN"));
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(ErrorCode.ENTERPRISE_STATUS_CONFLICT, "手机号或统一社会信用代码已注册");
        }
    }

    /** Creates a development registration code in Redis without exposing the configured code. */
    public SmsCodeResponse sendRegistrationCode(String mobile) {
        if (userRepository.findByMobile(mobile).isPresent()) {
            throw new BusinessException(ErrorCode.MOBILE_ALREADY_REGISTERED);
        }
        Duration ttl = Duration.ofMinutes(properties.auth().smsCodeExpireMinutes());
        authStateStore.saveRegistrationCode(mobile, properties.auth().mockSmsCode(), ttl);
        return new SmsCodeResponse(ttl.toSeconds());
    }

    /** Registers an active personal user, assigns USER, and returns a new token pair. */
    @Transactional
    public TokenPairResponse register(RegisterRequest request) {
        if (userRepository.findByMobile(request.mobile()).isPresent()) {
            throw new BusinessException(ErrorCode.MOBILE_ALREADY_REGISTERED);
        }
        if (!authStateStore.consumeRegistrationCode(request.mobile(), request.smsCode())) {
            throw new BusinessException(ErrorCode.INVALID_SMS_CODE);
        }
        String nickname = request.nickname() == null || request.nickname().isBlank()
                ? "用户" + request.mobile().substring(7)
                : request.nickname().trim();
        try {
            SysUserEntity user = userRepository.createUser(
                    request.mobile(), nickname, passwordEncoder.encode(request.password()), now());
            userRepository.assignRole(user.getId(), "USER");
            return issueTokenPair(user, Set.of("USER"));
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(ErrorCode.MOBILE_ALREADY_REGISTERED);
        }
    }

    /** Authenticates a user with BCrypt and enforces the Redis login-failure lock. */
    @Transactional
    public TokenPairResponse login(LoginRequest request) {
        if (authStateStore.isLoginBlocked(request.mobile(), properties.auth().maxLoginFailures())) {
            throw new BusinessException(ErrorCode.LOGIN_RATE_LIMITED);
        }
        SysUserEntity user = userRepository.findByMobile(request.mobile()).orElse(null);
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            authStateStore.recordLoginFailure(
                    request.mobile(), Duration.ofMinutes(properties.auth().loginLockMinutes()));
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }
        if (!"ACTIVE".equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }
        authStateStore.clearLoginFailures(request.mobile());
        userRepository.updateLastLogin(user.getId(), now());
        return issueTokenPair(user, userRepository.findRoleCodes(user.getId()));
    }

    /** Rotates a valid refresh token and issues a fresh access token. */
    @Transactional
    public TokenPairResponse refresh(String refreshToken) {
        String currentHash = Hashes.sha256(refreshToken);
        RefreshTokenEntity current = refreshTokenRepository.findByHash(currentHash)
                .filter(token -> token.getRevokedAt() == null)
                .filter(token -> token.getExpiresAt().isAfter(now()))
                .orElseThrow(() -> new BusinessException(ErrorCode.TOKEN_INVALID));
        SysUserEntity user = userRepository.findById(current.getUserId())
                .orElseThrow(() -> new BusinessException(ErrorCode.TOKEN_INVALID));
        if (!"ACTIVE".equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }

        String replacement = newRefreshToken();
        String replacementHash = Hashes.sha256(replacement);
        LocalDateTime refreshExpiresAt = refreshExpiresAt();
        refreshTokenRepository.save(user.getId(), replacementHash, refreshExpiresAt);
        if (!refreshTokenRepository.rotate(currentHash, replacementHash, now())) {
            throw new BusinessException(ErrorCode.TOKEN_INVALID);
        }
        return buildTokenPair(
                user,
                userRepository.findRoleCodes(user.getId()),
                replacement,
                refreshExpiresAt);
    }

    /** Revokes the supplied refresh token and blacklists the current access token until expiry. */
    @Transactional
    public void logout(AuthenticatedUser principal, String refreshToken) {
        refreshTokenRepository.revokeForUser(Hashes.sha256(refreshToken), principal.userId(), now());
        Duration remaining = Duration.between(clock.instant(), principal.expiresAt());
        authStateStore.blacklistAccessToken(principal.tokenId(), remaining);
    }

    private TokenPairResponse issueTokenPair(SysUserEntity user, Set<String> roles) {
        String refreshToken = newRefreshToken();
        LocalDateTime refreshExpiresAt = refreshExpiresAt();
        refreshTokenRepository.save(user.getId(), Hashes.sha256(refreshToken), refreshExpiresAt);
        return buildTokenPair(user, roles, refreshToken, refreshExpiresAt);
    }

    private TokenPairResponse buildTokenPair(
            SysUserEntity user,
            Set<String> roles,
            String refreshToken,
            LocalDateTime refreshExpiresAt) {
        JwtTokenService.AccessToken accessToken = tokenService.issue(user.getId(), user.getMobile(), roles);
        AuthUserResponse userResponse = new AuthUserResponse(
                user.getId(), Masking.mobile(user.getMobile()), user.getNickname(), roles);
        return new TokenPairResponse(
                "Bearer",
                accessToken.value(),
                accessToken.expiresInSeconds(),
                refreshToken,
                refreshExpiresAt.atOffset(BUSINESS_ZONE_OFFSET),
                userResponse);
    }

    private String newRefreshToken() {
        byte[] bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private LocalDateTime refreshExpiresAt() {
        Instant expiresAt = clock.instant().plus(Duration.ofDays(properties.auth().refreshTokenExpireDays()));
        return LocalDateTime.ofInstant(expiresAt, BUSINESS_ZONE_OFFSET);
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), BUSINESS_ZONE_OFFSET);
    }
}
