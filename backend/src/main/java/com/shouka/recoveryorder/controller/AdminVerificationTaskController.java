package com.shouka.recoveryorder.controller;

import com.shouka.common.response.ApiResponse;
import com.shouka.common.response.PageResponse;
import com.shouka.recoveryorder.dto.RiskDtos.VerificationTaskResponse;
import com.shouka.recoveryorder.service.VerificationTaskReadService;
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
@RequestMapping("/api/v1/admin/verification-tasks")
@Tag(name = "验卡任务", description = "验卡任务状态和重试结果查询")
public class AdminVerificationTaskController {
    private final VerificationTaskReadService service;

    public AdminVerificationTaskController(VerificationTaskReadService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "分页查询验卡任务")
    public ApiResponse<PageResponse<VerificationTaskResponse>> list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) long pageSize) {
        return ApiResponse.success(service.list(status, page, pageSize));
    }
}
