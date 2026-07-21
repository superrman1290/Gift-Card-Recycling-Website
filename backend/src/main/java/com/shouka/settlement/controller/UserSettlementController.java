package com.shouka.settlement.controller;

import com.shouka.common.response.ApiResponse;
import com.shouka.common.security.AuthenticatedUser;
import com.shouka.settlement.dto.SettlementDtos.SettlementDetailResponse;
import com.shouka.settlement.service.SettlementApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me/orders/{orderId}/settlement")
@Tag(name = "用户结算结果", description = "查询本人订单结算、支付和对账结果")
public class UserSettlementController {
    private final SettlementApplicationService service;

    public UserSettlementController(SettlementApplicationService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "查询本人订单结算结果")
    public ApiResponse<SettlementDetailResponse> get(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long orderId) {
        return ApiResponse.success(service.getForUser(principal.userId(), orderId));
    }
}
