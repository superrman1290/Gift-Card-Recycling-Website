package com.shouka.quotation.controller;

import com.shouka.common.response.ApiResponse;
import com.shouka.common.security.AuthenticatedUser;
import com.shouka.quotation.dto.QuotationDtos.RecoveryRateHistoryResponse;
import com.shouka.quotation.dto.QuotationDtos.RecoveryRateResponse;
import com.shouka.quotation.dto.QuotationDtos.RecoveryRateUpsertRequest;
import com.shouka.quotation.service.RecoveryRateApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/recovery-rates")
@Tag(name = "回收率管理", description = "逐卡种面值配置回收率和查询变更历史")
public class AdminRecoveryRateController {

    private final RecoveryRateApplicationService rateService;

    public AdminRecoveryRateController(RecoveryRateApplicationService rateService) {
        this.rateService = rateService;
    }

    @GetMapping
    @Operation(summary = "查询当前回收率")
    public ApiResponse<List<RecoveryRateResponse>> list(
            @RequestParam(required = false) Long productId) {
        return ApiResponse.success(rateService.list(productId));
    }

    @PutMapping("/{denominationId}")
    @Operation(summary = "新增或更新面值回收率")
    public ApiResponse<RecoveryRateResponse> upsert(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long denominationId,
            @Valid @RequestBody RecoveryRateUpsertRequest request) {
        return ApiResponse.success(rateService.upsert(denominationId, principal.userId(), request));
    }

    @GetMapping("/history")
    @Operation(summary = "查询回收率变更历史")
    public ApiResponse<List<RecoveryRateHistoryResponse>> history(
            @RequestParam(required = false) Long productId) {
        return ApiResponse.success(rateService.history(productId));
    }
}
