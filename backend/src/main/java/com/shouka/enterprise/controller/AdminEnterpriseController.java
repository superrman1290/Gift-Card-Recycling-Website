package com.shouka.enterprise.controller;

import com.shouka.common.response.ApiResponse;
import com.shouka.common.response.PageResponse;
import com.shouka.common.security.AuthenticatedUser;
import com.shouka.enterprise.dto.EnterpriseDtos.EnterpriseProfileResponse;
import com.shouka.enterprise.dto.EnterpriseDtos.EnterpriseReviewRequest;
import com.shouka.enterprise.service.EnterpriseManagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/admin/enterprises")
@Tag(name = "企业认证审核", description = "平台管理员审核企业认证")
public class AdminEnterpriseController {
    private final EnterpriseManagementService service;

    public AdminEnterpriseController(EnterpriseManagementService service) { this.service = service; }

    @GetMapping
    public ApiResponse<PageResponse<EnterpriseProfileResponse>> list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) long pageSize) {
        return ApiResponse.success(service.listForAdmin(status, page, pageSize));
    }

    @PostMapping("/{enterpriseId}/review")
    @Operation(summary = "审核企业认证")
    public ApiResponse<EnterpriseProfileResponse> review(@AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable Long enterpriseId, @Valid @RequestBody EnterpriseReviewRequest request) {
        return ApiResponse.success(service.review(admin.userId(), enterpriseId, request));
    }
}
