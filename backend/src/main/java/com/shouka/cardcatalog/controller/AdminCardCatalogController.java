package com.shouka.cardcatalog.controller;

import com.shouka.cardcatalog.dto.CatalogDtos.CategoryResponse;
import com.shouka.cardcatalog.dto.CatalogDtos.CategoryUpsertRequest;
import com.shouka.cardcatalog.dto.CatalogDtos.DenominationResponse;
import com.shouka.cardcatalog.dto.CatalogDtos.DenominationUpsertRequest;
import com.shouka.cardcatalog.dto.CatalogDtos.EnabledRequest;
import com.shouka.cardcatalog.dto.CatalogDtos.ProductResponse;
import com.shouka.cardcatalog.dto.CatalogDtos.ProductUpsertRequest;
import com.shouka.cardcatalog.service.CardCatalogApplicationService;
import com.shouka.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/card-catalog")
@Tag(name = "卡券目录管理", description = "分类、卡种和面值配置")
public class AdminCardCatalogController {

    private final CardCatalogApplicationService catalogService;

    public AdminCardCatalogController(CardCatalogApplicationService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/categories")
    @Operation(summary = "查询全部分类")
    public ApiResponse<List<CategoryResponse>> categories() {
        return ApiResponse.success(catalogService.listAdminCategories());
    }

    @PostMapping("/categories")
    @Operation(summary = "新增分类")
    public ApiResponse<CategoryResponse> createCategory(
            @Valid @RequestBody CategoryUpsertRequest request) {
        return ApiResponse.success(catalogService.createCategory(request));
    }

    @PutMapping("/categories/{categoryId}")
    @Operation(summary = "编辑分类")
    public ApiResponse<CategoryResponse> updateCategory(
            @PathVariable Long categoryId,
            @Valid @RequestBody CategoryUpsertRequest request) {
        return ApiResponse.success(catalogService.updateCategory(categoryId, request));
    }

    @PatchMapping("/categories/{categoryId}/status")
    @Operation(summary = "启用或停用分类")
    public ApiResponse<CategoryResponse> categoryStatus(
            @PathVariable Long categoryId,
            @RequestBody EnabledRequest request) {
        return ApiResponse.success(catalogService.setCategoryEnabled(categoryId, request.enabled()));
    }

    @GetMapping("/products")
    @Operation(summary = "查询全部卡种")
    public ApiResponse<List<ProductResponse>> products(
            @RequestParam(required = false) Long categoryId) {
        return ApiResponse.success(catalogService.listAdminProducts(categoryId));
    }

    @PostMapping("/products")
    @Operation(summary = "新增卡种")
    public ApiResponse<ProductResponse> createProduct(
            @Valid @RequestBody ProductUpsertRequest request) {
        return ApiResponse.success(catalogService.createProduct(request));
    }

    @PutMapping("/products/{productId}")
    @Operation(summary = "编辑卡种")
    public ApiResponse<ProductResponse> updateProduct(
            @PathVariable Long productId,
            @Valid @RequestBody ProductUpsertRequest request) {
        return ApiResponse.success(catalogService.updateProduct(productId, request));
    }

    @PatchMapping("/products/{productId}/status")
    @Operation(summary = "启用或停用卡种")
    public ApiResponse<ProductResponse> productStatus(
            @PathVariable Long productId,
            @RequestBody EnabledRequest request) {
        return ApiResponse.success(catalogService.setProductEnabled(productId, request.enabled()));
    }

    @PostMapping("/products/{productId}/denominations")
    @Operation(summary = "新增面值")
    public ApiResponse<DenominationResponse> createDenomination(
            @PathVariable Long productId,
            @Valid @RequestBody DenominationUpsertRequest request) {
        return ApiResponse.success(catalogService.createDenomination(productId, request));
    }

    @PutMapping("/denominations/{denominationId}")
    @Operation(summary = "编辑面值")
    public ApiResponse<DenominationResponse> updateDenomination(
            @PathVariable Long denominationId,
            @Valid @RequestBody DenominationUpsertRequest request) {
        return ApiResponse.success(catalogService.updateDenomination(denominationId, request));
    }

    @PatchMapping("/denominations/{denominationId}/status")
    @Operation(summary = "启用或停用面值")
    public ApiResponse<DenominationResponse> denominationStatus(
            @PathVariable Long denominationId,
            @RequestBody EnabledRequest request) {
        return ApiResponse.success(catalogService.setDenominationEnabled(denominationId, request.enabled()));
    }
}
