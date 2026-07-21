package com.shouka.common.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @Valid Auth auth,
        @Valid Crypto crypto,
        BootstrapAdmin bootstrapAdmin,
        @Valid EnterpriseApi enterpriseApi) {

    public record Auth(
            @NotBlank String jwtSecret,
            @Min(1) long accessTokenExpireMinutes,
            @Min(1) long refreshTokenExpireDays,
            @Min(1) long smsCodeExpireMinutes,
            @Pattern(regexp = "\\d{6}") String mockSmsCode,
            @Min(1) int maxLoginFailures,
            @Min(1) long loginLockMinutes) {
    }

    public record Crypto(
            @NotBlank String key,
            @NotBlank String keyVersion) {
    }

    public record BootstrapAdmin(
            boolean enabled,
            String mobile,
            String password) {
    }

    public record EnterpriseApi(
            @Min(1) long timestampToleranceSeconds,
            @Min(1) long nonceExpireMinutes,
            @Min(1) long rateLimitPerMinute) {
    }
}
