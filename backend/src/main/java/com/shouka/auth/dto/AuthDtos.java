package com.shouka.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.Set;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record SendSmsCodeRequest(
            @NotBlank
            @Pattern(regexp = "^1[3-9]\\d{9}$", message = "请输入正确的手机号")
            String mobile) {
    }

    public record SmsCodeResponse(long expiresInSeconds) {
    }

    public record RegisterRequest(
            @NotBlank
            @Pattern(regexp = "^1[3-9]\\d{9}$", message = "请输入正确的手机号")
            String mobile,
            @NotBlank
            @Pattern(regexp = "^\\d{6}$", message = "短信验证码必须为 6 位数字")
            String smsCode,
            @NotBlank
            @Pattern(
                    regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,64}$",
                    message = "密码需包含大写字母、小写字母和数字，长度为 8 至 64 位")
            String password,
            @Size(max = 64, message = "昵称不能超过 64 个字符")
            String nickname) {
    }

    public record LoginRequest(
            @NotBlank
            @Pattern(regexp = "^1[3-9]\\d{9}$", message = "请输入正确的手机号")
            String mobile,
            @NotBlank String password) {
    }

    public record RefreshTokenRequest(@NotBlank String refreshToken) {
    }

    public record LogoutRequest(@NotBlank String refreshToken) {
    }

    public record AuthUserResponse(
            Long id,
            String mobile,
            String nickname,
            Set<String> roles) {

        public AuthUserResponse {
            roles = Set.copyOf(roles);
        }
    }

    public record TokenPairResponse(
            String tokenType,
            String accessToken,
            long expiresInSeconds,
            String refreshToken,
            OffsetDateTime refreshTokenExpiresAt,
            AuthUserResponse user) {
    }
}
