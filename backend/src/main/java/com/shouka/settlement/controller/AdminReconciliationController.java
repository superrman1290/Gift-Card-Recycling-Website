package com.shouka.settlement.controller;

import com.shouka.common.response.ApiResponse;
import com.shouka.common.response.PageResponse;
import com.shouka.settlement.dto.SettlementDtos.ReconciliationResponse;
import com.shouka.settlement.service.SettlementApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/admin/reconciliations")
@Tag(name = "基础对账", description = "支付金额与订单结算金额自动核对")
public class AdminReconciliationController {
    private final SettlementApplicationService service;

    public AdminReconciliationController(SettlementApplicationService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "分页查询对账结果")
    public ApiResponse<PageResponse<ReconciliationResponse>> list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) long pageSize) {
        return ApiResponse.success(service.listReconciliations(status, page, pageSize));
    }
}
