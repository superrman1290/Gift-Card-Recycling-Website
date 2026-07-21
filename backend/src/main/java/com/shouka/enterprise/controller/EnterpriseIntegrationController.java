package com.shouka.enterprise.controller;

import com.shouka.common.response.ApiResponse;
import com.shouka.common.response.PageResponse;
import com.shouka.common.security.AuthenticatedUser;
import com.shouka.enterprise.dto.EnterpriseDtos.ApiKeyCreateRequest;
import com.shouka.enterprise.dto.EnterpriseDtos.ApiKeyCreatedResponse;
import com.shouka.enterprise.dto.EnterpriseDtos.ApiKeyResponse;
import com.shouka.enterprise.dto.EnterpriseDtos.ApiRequestLogResponse;
import com.shouka.enterprise.dto.EnterpriseDtos.EnterpriseSettlementResponse;
import com.shouka.enterprise.dto.EnterpriseDtos.IpWhitelistCreateRequest;
import com.shouka.enterprise.dto.EnterpriseDtos.IpWhitelistResponse;
import com.shouka.enterprise.service.EnterpriseIntegrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/enterprise")
@Tag(name = "企业开放接口配置", description = "API Key、IP 白名单、调用日志和企业结算")
public class EnterpriseIntegrationController {
    private final EnterpriseIntegrationService service;

    public EnterpriseIntegrationController(EnterpriseIntegrationService service) { this.service = service; }

    @GetMapping("/api-keys")
    public ApiResponse<List<ApiKeyResponse>> keys(@AuthenticationPrincipal AuthenticatedUser user) {
        return ApiResponse.success(service.listKeys(user.userId()));
    }

    @PostMapping("/api-keys")
    @Operation(summary = "创建 API Key，Secret 仅返回一次")
    public ApiResponse<ApiKeyCreatedResponse> createKey(@AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ApiKeyCreateRequest request) {
        return ApiResponse.success(service.createKey(user.userId(), request.name()));
    }

    @PostMapping("/api-keys/{keyId}/revoke")
    public ApiResponse<ApiKeyResponse> revokeKey(@AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long keyId) {
        return ApiResponse.success(service.revokeKey(user.userId(), keyId));
    }

    @GetMapping("/ip-whitelist")
    public ApiResponse<List<IpWhitelistResponse>> ips(@AuthenticationPrincipal AuthenticatedUser user) {
        return ApiResponse.success(service.listIps(user.userId()));
    }

    @PostMapping("/ip-whitelist")
    public ApiResponse<IpWhitelistResponse> addIp(@AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody IpWhitelistCreateRequest request) {
        return ApiResponse.success(service.addIp(user.userId(), request));
    }

    @DeleteMapping("/ip-whitelist/{itemId}")
    public ApiResponse<Void> deleteIp(@AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long itemId) {
        service.deleteIp(user.userId(), itemId);
        return ApiResponse.success(null);
    }

    @GetMapping("/api-logs")
    public ApiResponse<PageResponse<ApiRequestLogResponse>> logs(@AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) long pageSize) {
        return ApiResponse.success(service.logs(user.userId(), page, pageSize));
    }

    @GetMapping("/settlements")
    public ApiResponse<PageResponse<EnterpriseSettlementResponse>> settlements(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) long pageSize) {
        return ApiResponse.success(service.settlements(user.userId(), page, pageSize));
    }
}
