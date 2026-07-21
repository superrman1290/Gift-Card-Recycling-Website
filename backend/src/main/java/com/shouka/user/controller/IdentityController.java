package com.shouka.user.controller;

import com.shouka.common.response.ApiResponse;
import com.shouka.common.security.AuthenticatedUser;
import com.shouka.user.dto.UserDtos.IdentityResponse;
import com.shouka.user.dto.UserDtos.IdentitySubmitRequest;
import com.shouka.user.service.IdentityApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me/identity")
@Tag(name = "实名认证", description = "个人实名认证提交与状态")
public class IdentityController {

    private final IdentityApplicationService identityService;

    public IdentityController(IdentityApplicationService identityService) {
        this.identityService = identityService;
    }

    @GetMapping
    @Operation(summary = "查询实名认证状态")
    public ApiResponse<IdentityResponse> get(
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ApiResponse.success(identityService.getForUser(principal.userId()));
    }

    @PostMapping
    @Operation(summary = "提交或重新提交实名认证")
    public ApiResponse<IdentityResponse> submit(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody IdentitySubmitRequest request) {
        return ApiResponse.success(identityService.submit(principal.userId(), request));
    }
}
