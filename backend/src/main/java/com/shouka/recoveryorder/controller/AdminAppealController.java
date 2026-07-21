package com.shouka.recoveryorder.controller;

import com.shouka.common.response.ApiResponse;
import com.shouka.common.response.PageResponse;
import com.shouka.common.security.AuthenticatedUser;
import com.shouka.recoveryorder.dto.RiskDtos.AppealResponse;
import com.shouka.recoveryorder.dto.RiskDtos.AppealReviewRequest;
import com.shouka.recoveryorder.service.OrderAppealService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/admin/appeals")
@Tag(name = "订单申诉管理", description = "冻结订单申诉列表与处理")
public class AdminAppealController {
    private final OrderAppealService service;

    public AdminAppealController(OrderAppealService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "分页查询订单申诉")
    public ApiResponse<PageResponse<AppealResponse>> list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) long pageSize) {
        return ApiResponse.success(service.listForAdmin(status, page, pageSize));
    }

    @PatchMapping("/{appealId}")
    @Operation(summary = "处理订单申诉")
    public ApiResponse<AppealResponse> review(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long appealId,
            @Valid @RequestBody AppealReviewRequest request) {
        return ApiResponse.success(service.review(appealId, principal.userId(), request));
    }
}
