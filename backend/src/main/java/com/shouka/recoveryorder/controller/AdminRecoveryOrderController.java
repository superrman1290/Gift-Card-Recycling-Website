package com.shouka.recoveryorder.controller;

import com.shouka.common.response.ApiResponse;
import com.shouka.common.response.PageResponse;
import com.shouka.recoveryorder.dto.RecoveryOrderDtos.OrderDetailResponse;
import com.shouka.recoveryorder.dto.RecoveryOrderDtos.OrderListItemResponse;
import com.shouka.recoveryorder.dto.RecoveryOrderDtos.OrderQuery;
import com.shouka.recoveryorder.service.RecoveryOrderApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/admin/orders")
@Tag(name = "回收订单管理", description = "平台订单列表和脱敏详情")
public class AdminRecoveryOrderController {

    private final RecoveryOrderApplicationService orderService;

    public AdminRecoveryOrderController(RecoveryOrderApplicationService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    @Operation(summary = "分页查询平台订单")
    public ApiResponse<PageResponse<OrderListItemResponse>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Long userId,
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) long pageSize) {
        return ApiResponse.success(orderService.listForAdmin(
                new OrderQuery(status, productId, userId, page, pageSize)));
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "查询平台订单详情")
    public ApiResponse<OrderDetailResponse> get(@PathVariable Long orderId) {
        return ApiResponse.success(orderService.getForAdmin(orderId));
    }
}
