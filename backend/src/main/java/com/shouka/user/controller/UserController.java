package com.shouka.user.controller;

import com.shouka.common.response.ApiResponse;
import com.shouka.common.security.AuthenticatedUser;
import com.shouka.user.dto.UserDtos.SubmissionEligibilityResponse;
import com.shouka.user.dto.UserDtos.UserProfileResponse;
import com.shouka.user.service.IdentityApplicationService;
import com.shouka.user.service.UserApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me")
@Tag(name = "个人用户", description = "个人资料与业务资格")
public class UserController {

    private final UserApplicationService userService;
    private final IdentityApplicationService identityService;

    public UserController(
            UserApplicationService userService,
            IdentityApplicationService identityService) {
        this.userService = userService;
        this.identityService = identityService;
    }

    @GetMapping
    @Operation(summary = "获取当前用户资料")
    public ApiResponse<UserProfileResponse> profile(
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ApiResponse.success(userService.getProfile(principal.userId()));
    }

    @GetMapping("/submission-eligibility")
    @Operation(summary = "检查礼品卡提交资格")
    public ApiResponse<SubmissionEligibilityResponse> submissionEligibility(
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ApiResponse.success(identityService.submissionEligibility(principal.userId()));
    }
}
