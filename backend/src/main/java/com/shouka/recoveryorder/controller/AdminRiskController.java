package com.shouka.recoveryorder.controller;

import com.shouka.common.response.ApiResponse;
import com.shouka.common.response.PageResponse;
import com.shouka.common.security.AuthenticatedUser;
import com.shouka.recoveryorder.dto.RiskDtos.RiskQuery;
import com.shouka.recoveryorder.dto.RiskDtos.RiskReviewRequest;
import com.shouka.recoveryorder.dto.RiskDtos.RiskReviewResponse;
import com.shouka.recoveryorder.service.RiskReviewService;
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
@RequestMapping("/api/v1/admin/risk-reviews")
@Tag(name = "风控审核", description = "基础风控命中与人工审核")
public class AdminRiskController {
    private final RiskReviewService service;

    public AdminRiskController(RiskReviewService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "分页查询风控审核")
    public ApiResponse<PageResponse<RiskReviewResponse>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) long pageSize) {
        return ApiResponse.success(service.list(new RiskQuery(status, riskLevel, page, pageSize)));
    }

    @GetMapping("/{reviewId}")
    @Operation(summary = "查询风控审核详情")
    public ApiResponse<RiskReviewResponse> get(@PathVariable Long reviewId) {
        return ApiResponse.success(service.get(reviewId));
    }

    @PatchMapping("/{reviewId}")
    @Operation(summary = "人工处理风控审核")
    public ApiResponse<RiskReviewResponse> review(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long reviewId,
            @Valid @RequestBody RiskReviewRequest request) {
        return ApiResponse.success(service.review(reviewId, principal.userId(), request));
    }
}
