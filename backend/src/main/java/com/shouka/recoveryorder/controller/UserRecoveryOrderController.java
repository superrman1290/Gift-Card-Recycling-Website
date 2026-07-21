package com.shouka.recoveryorder.controller;

import com.shouka.common.response.ApiResponse;
import com.shouka.common.response.PageResponse;
import com.shouka.common.security.AuthenticatedUser;
import com.shouka.recoveryorder.dto.RecoveryOrderDtos.CreateOrderRequest;
import com.shouka.recoveryorder.dto.RecoveryOrderDtos.OrderDetailResponse;
import com.shouka.recoveryorder.dto.RecoveryOrderDtos.OrderListItemResponse;
import com.shouka.recoveryorder.service.RecoveryOrderApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/users/me/orders")
@Tag(name = "用户回收订单", description = "提交卡券并查询本人订单")
public class UserRecoveryOrderController {

    private final RecoveryOrderApplicationService orderService;

    public UserRecoveryOrderController(RecoveryOrderApplicationService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @Operation(summary = "创建回收订单")
    public ApiResponse<OrderDetailResponse> create(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestHeader(value = "X-Device-Id", required = false)
            @Size(min = 8, max = 128) @Pattern(regexp = "^[A-Za-z0-9._:-]+$") String deviceId,
            HttpServletRequest servletRequest,
            @Valid @RequestBody CreateOrderRequest request) {
        return ApiResponse.success(orderService.create(
                principal.userId(), request,
                new RecoveryOrderApplicationService.OrderSubmissionContext(
                        servletRequest.getRemoteAddr(), deviceId)));
    }

    @GetMapping
    @Operation(summary = "分页查询本人订单")
    public ApiResponse<PageResponse<OrderListItemResponse>> list(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) long pageSize) {
        return ApiResponse.success(orderService.listForUser(principal.userId(), status, page, pageSize));
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "查询本人订单详情")
    public ApiResponse<OrderDetailResponse> get(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long orderId) {
        return ApiResponse.success(orderService.getForUser(principal.userId(), orderId));
    }
}
