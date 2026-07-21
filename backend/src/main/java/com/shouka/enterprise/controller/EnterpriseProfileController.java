package com.shouka.enterprise.controller;

import com.shouka.common.response.ApiResponse;
import com.shouka.common.security.AuthenticatedUser;
import com.shouka.enterprise.dto.EnterpriseDtos.EnterpriseOverviewResponse;
import com.shouka.enterprise.dto.EnterpriseDtos.EnterpriseProfileResponse;
import com.shouka.enterprise.dto.EnterpriseDtos.MemberCreateRequest;
import com.shouka.enterprise.dto.EnterpriseDtos.MemberResponse;
import com.shouka.enterprise.dto.EnterpriseDtos.MemberStatusRequest;
import com.shouka.enterprise.service.EnterpriseManagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/enterprise")
@Tag(name = "企业资料与成员", description = "企业认证资料、总览和成员权限")
public class EnterpriseProfileController {
    private final EnterpriseManagementService service;

    public EnterpriseProfileController(EnterpriseManagementService service) { this.service = service; }

    @GetMapping
    @Operation(summary = "企业工作台总览")
    public ApiResponse<EnterpriseOverviewResponse> overview(@AuthenticationPrincipal AuthenticatedUser user) {
        return ApiResponse.success(service.overview(user.userId()));
    }

    @GetMapping("/profile")
    @Operation(summary = "查看当前企业认证资料")
    public ApiResponse<EnterpriseProfileResponse> profile(@AuthenticationPrincipal AuthenticatedUser user) {
        return ApiResponse.success(service.profile(user.userId()));
    }

    @GetMapping("/members")
    @Operation(summary = "企业管理员查看成员")
    public ApiResponse<List<MemberResponse>> members(@AuthenticationPrincipal AuthenticatedUser user) {
        return ApiResponse.success(service.members(user.userId()));
    }

    @PostMapping("/members")
    @Operation(summary = "添加已注册成员")
    public ApiResponse<MemberResponse> addMember(@AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody MemberCreateRequest request) {
        return ApiResponse.success(service.addMember(user.userId(), request));
    }

    @PatchMapping("/members/{memberId}/status")
    @Operation(summary = "启用或停用企业成员")
    public ApiResponse<MemberResponse> updateMember(@AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long memberId, @Valid @RequestBody MemberStatusRequest request) {
        return ApiResponse.success(service.updateMemberStatus(user.userId(), memberId, request.status()));
    }
}
