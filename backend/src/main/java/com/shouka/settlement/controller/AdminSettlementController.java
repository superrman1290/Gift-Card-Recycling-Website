package com.shouka.settlement.controller;

import com.shouka.common.response.ApiResponse;
import com.shouka.common.response.PageResponse;
import com.shouka.common.security.AuthenticatedUser;
import com.shouka.settlement.dto.SettlementDtos.CreatePaymentRequest;
import com.shouka.settlement.dto.SettlementDtos.CreateSettlementRequest;
import com.shouka.settlement.dto.SettlementDtos.SettlementDetailResponse;
import com.shouka.settlement.dto.SettlementDtos.SettlementListItemResponse;
import com.shouka.settlement.service.SettlementApplicationService;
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
@RequestMapping("/api/v1/admin/settlements")
@Tag(name = "结算与支付", description = "结算单、模拟支付和结果查询")
public class AdminSettlementController {
    private final SettlementApplicationService service;

    public AdminSettlementController(SettlementApplicationService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "创建结算单")
    public ApiResponse<SettlementDetailResponse> create(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody CreateSettlementRequest request) {
        return ApiResponse.success(service.createSettlement(request.orderId(), principal.userId()));
    }

    @GetMapping
    @Operation(summary = "分页查询结算单")
    public ApiResponse<PageResponse<SettlementListItemResponse>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long orderId,
            @RequestParam(required = false) Long userId,
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) long pageSize) {
        return ApiResponse.success(service.list(status, orderId, userId, page, pageSize));
    }

    @GetMapping("/{settlementId}")
    @Operation(summary = "查询结算详情")
    public ApiResponse<SettlementDetailResponse> get(@PathVariable Long settlementId) {
        return ApiResponse.success(service.get(settlementId));
    }

    @PostMapping("/{settlementId}/payments")
    @Operation(summary = "发起幂等模拟支付")
    public ApiResponse<SettlementDetailResponse> pay(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long settlementId,
            @Valid @RequestBody CreatePaymentRequest request) {
        return ApiResponse.success(service.pay(
                settlementId, request.idempotencyKey(), principal.userId()));
    }
}
