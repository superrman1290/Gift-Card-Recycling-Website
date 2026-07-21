package com.shouka.inventory.controller;

import com.shouka.common.response.ApiResponse;
import com.shouka.common.response.PageResponse;
import com.shouka.common.security.AuthenticatedUser;
import com.shouka.inventory.dto.InventoryDtos.InventoryResponse;
import com.shouka.inventory.dto.InventoryDtos.InventoryStatusRequest;
import com.shouka.inventory.service.InventoryApplicationService;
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
@RequestMapping("/api/v1/admin/inventory")
@Tag(name = "卡券库存", description = "库存查询与状态管理")
public class AdminInventoryController {
    private final InventoryApplicationService service;

    public AdminInventoryController(InventoryApplicationService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "分页查询库存")
    public ApiResponse<PageResponse<InventoryResponse>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Long orderId,
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) long pageSize) {
        return ApiResponse.success(service.list(status, productId, orderId, page, pageSize));
    }

    @GetMapping("/{inventoryId}")
    @Operation(summary = "查询库存详情和历史")
    public ApiResponse<InventoryResponse> get(@PathVariable Long inventoryId) {
        return ApiResponse.success(service.get(inventoryId));
    }

    @PatchMapping("/{inventoryId}/status")
    @Operation(summary = "更新库存状态")
    public ApiResponse<InventoryResponse> updateStatus(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long inventoryId,
            @Valid @RequestBody InventoryStatusRequest request) {
        return ApiResponse.success(service.updateStatus(
                inventoryId, principal.userId(), request));
    }
}
