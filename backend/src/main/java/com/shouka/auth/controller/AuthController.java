package com.shouka.auth.controller;

import com.shouka.auth.dto.AuthDtos.LoginRequest;
import com.shouka.auth.dto.AuthDtos.LogoutRequest;
import com.shouka.auth.dto.AuthDtos.RefreshTokenRequest;
import com.shouka.auth.dto.AuthDtos.RegisterRequest;
import com.shouka.auth.dto.AuthDtos.SendSmsCodeRequest;
import com.shouka.auth.dto.AuthDtos.SmsCodeResponse;
import com.shouka.auth.dto.AuthDtos.TokenPairResponse;
import com.shouka.auth.service.AuthApplicationService;
import com.shouka.common.response.ApiResponse;
import com.shouka.common.security.AuthenticatedUser;
import com.shouka.enterprise.dto.EnterpriseDtos.EnterpriseRegisterRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "用户认证", description = "手机号注册、登录和令牌生命周期")
public class AuthController {

    private final AuthApplicationService authService;

    public AuthController(AuthApplicationService authService) {
        this.authService = authService;
    }

    @PostMapping("/sms/register")
    @Operation(summary = "发送模拟注册短信验证码")
    public ApiResponse<SmsCodeResponse> sendRegistrationCode(
            @Valid @RequestBody SendSmsCodeRequest request) {
        return ApiResponse.success(authService.sendRegistrationCode(request.mobile()));
    }

    @PostMapping("/register")
    @Operation(summary = "手机号注册")
    public ApiResponse<TokenPairResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.success(authService.register(request));
    }

    @PostMapping("/enterprise/register")
    @Operation(summary = "注册企业管理员并提交企业认证")
    public ApiResponse<TokenPairResponse> registerEnterprise(
            @Valid @RequestBody EnterpriseRegisterRequest request) {
        return ApiResponse.success(authService.registerEnterprise(request));
    }

    @PostMapping("/login")
    @Operation(summary = "密码登录")
    public ApiResponse<TokenPairResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success(authService.login(request));
    }

    @PostMapping("/refresh")
    @Operation(summary = "刷新并旋转令牌")
    public ApiResponse<TokenPairResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ApiResponse.success(authService.refresh(request.refreshToken()));
    }

    @PostMapping("/logout")
    @Operation(summary = "退出登录并使当前令牌失效")
    public ApiResponse<Void> logout(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody LogoutRequest request) {
        authService.logout(principal, request.refreshToken());
        return ApiResponse.success(null);
    }
}
