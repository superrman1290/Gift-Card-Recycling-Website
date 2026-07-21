package com.shouka.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shouka.auth.dto.AuthDtos.LoginRequest;
import com.shouka.auth.dto.AuthDtos.RegisterRequest;
import com.shouka.auth.repository.RefreshTokenRepository;
import com.shouka.common.config.AppProperties;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.common.util.Hashes;
import com.shouka.user.model.SysUserEntity;
import com.shouka.user.repository.UserRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthApplicationServiceTest {

    private static final Instant NOW = Instant.parse("2026-07-20T07:00:00Z");
    private static final String MOBILE = "13800138000";

    @Mock
    private AuthStateStore authStateStore;
    @Mock
    private UserRepository userRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private JwtTokenService tokenService;
    @Mock
    private PasswordEncoder passwordEncoder;

    private AuthApplicationService service;

    @BeforeEach
    void setUp() {
        AppProperties properties = properties();
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        service = new AuthApplicationService(
                properties,
                authStateStore,
                userRepository,
                refreshTokenRepository,
                tokenService,
                passwordEncoder,
                clock);
    }

    @Test
    void registerStoresOnlyRefreshTokenHashAndAssignsUserRole() {
        SysUserEntity user = activeUser(42L);
        when(userRepository.findByMobile(MOBILE)).thenReturn(Optional.empty());
        when(authStateStore.consumeRegistrationCode(MOBILE, "246810")).thenReturn(true);
        when(passwordEncoder.encode("Example@123")).thenReturn("$2a$encoded");
        when(userRepository.createUser(eq(MOBILE), eq("阶段二用户"), eq("$2a$encoded"), any(LocalDateTime.class)))
                .thenReturn(user);
        when(tokenService.issue(42L, MOBILE, Set.of("USER")))
                .thenReturn(new JwtTokenService.AccessToken(
                        "access-token", "token-id", NOW.plusSeconds(1800), 1800));

        var response = service.register(new RegisterRequest(
                MOBILE, "246810", "Example@123", " 阶段二用户 "));

        ArgumentCaptor<String> storedHash = ArgumentCaptor.forClass(String.class);
        verify(refreshTokenRepository).save(eq(42L), storedHash.capture(), any(LocalDateTime.class));
        verify(userRepository).assignRole(42L, "USER");
        assertThat(response.refreshToken()).hasSize(64);
        assertThat(storedHash.getValue())
                .isEqualTo(Hashes.sha256(response.refreshToken()))
                .isNotEqualTo(response.refreshToken());
        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.user().mobile()).isEqualTo("138****8000");
        assertThat(response.user().roles()).containsExactly("USER");
    }

    @Test
    void loginRecordsFailureWithoutRevealingWhetherMobileExists() {
        when(authStateStore.isLoginBlocked(MOBILE, 5)).thenReturn(false);
        when(userRepository.findByMobile(MOBILE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest(MOBILE, "WrongPassword1")))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INVALID_CREDENTIALS));

        verify(authStateStore).recordLoginFailure(MOBILE, Duration.ofMinutes(15));
    }

    private AppProperties properties() {
        String key = Base64.getEncoder().encodeToString(new byte[32]);
        return new AppProperties(
                new AppProperties.Auth(key, 30, 7, 5, "246810", 5, 15),
                new AppProperties.Crypto(key, "v1"),
                new AppProperties.BootstrapAdmin(false, "", ""),
                new AppProperties.EnterpriseApi(300, 10, 60));
    }

    private SysUserEntity activeUser(Long id) {
        SysUserEntity user = new SysUserEntity();
        user.setId(id);
        user.setMobile(MOBILE);
        user.setNickname("阶段二用户");
        user.setStatus("ACTIVE");
        return user;
    }
}
