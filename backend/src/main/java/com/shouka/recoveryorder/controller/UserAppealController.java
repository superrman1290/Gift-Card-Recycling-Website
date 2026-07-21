package com.shouka.recoveryorder.controller;

import com.shouka.common.response.ApiResponse;
import com.shouka.common.security.AuthenticatedUser;
import com.shouka.recoveryorder.dto.RiskDtos.AppealRequest;
import com.shouka.recoveryorder.dto.RiskDtos.AppealResponse;
import com.shouka.recoveryorder.service.OrderAppealService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me/orders/{orderId}/appeal")
@Tag(name = "订单申诉", description = "用户冻结订单申诉")
public class UserAppealController {
    private final OrderAppealService service;

    public UserAppealController(OrderAppealService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "提交冻结订单申诉")
    public ApiResponse<AppealResponse> submit(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long orderId,
            @Valid @RequestBody AppealRequest request) {
        return ApiResponse.success(service.submit(principal.userId(), orderId, request));
    }

    @GetMapping
    @Operation(summary = "查询本人订单最新申诉")
    public ApiResponse<AppealResponse> get(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long orderId) {
        return ApiResponse.success(service.getForUser(principal.userId(), orderId));
    }
}
