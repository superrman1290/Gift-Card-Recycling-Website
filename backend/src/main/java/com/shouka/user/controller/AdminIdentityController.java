package com.shouka.user.controller;

import com.shouka.common.response.ApiResponse;
import com.shouka.common.security.AuthenticatedUser;
import com.shouka.user.dto.UserDtos.IdentityResponse;
import com.shouka.user.dto.UserDtos.IdentityReviewRequest;
import com.shouka.user.service.IdentityApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/identity-verifications")
@Tag(name = "实名认证审核", description = "平台管理员实名审核")
public class AdminIdentityController {

    private final IdentityApplicationService identityService;

    public AdminIdentityController(IdentityApplicationService identityService) {
        this.identityService = identityService;
    }

    @GetMapping
    @Operation(summary = "查询实名认证审核列表")
    public ApiResponse<List<IdentityResponse>> list(
            @RequestParam(defaultValue = "PENDING") String status) {
        return ApiResponse.success(identityService.listForAdmin(status));
    }

    @PatchMapping("/{verificationId}")
    @Operation(summary = "审核实名认证")
    public ApiResponse<IdentityResponse> review(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long verificationId,
            @Valid @RequestBody IdentityReviewRequest request) {
        return ApiResponse.success(identityService.review(verificationId, principal.userId(), request));
    }
}
