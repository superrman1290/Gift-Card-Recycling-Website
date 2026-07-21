package com.shouka.cardcatalog.controller;

import com.shouka.cardcatalog.dto.CatalogDtos.CategoryResponse;
import com.shouka.cardcatalog.dto.CatalogDtos.ProductResponse;
import com.shouka.cardcatalog.service.CardCatalogApplicationService;
import com.shouka.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/cards")
@Tag(name = "卡券目录", description = "公开的卡券分类、卡种和面值")
public class CardCatalogController {

    private final CardCatalogApplicationService catalogService;

    public CardCatalogController(CardCatalogApplicationService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/categories")
    @Operation(summary = "查询启用的卡券分类")
    public ApiResponse<List<CategoryResponse>> categories() {
        return ApiResponse.success(catalogService.listVisibleCategories());
    }

    @GetMapping("/products")
    @Operation(summary = "查询启用的卡种")
    public ApiResponse<List<ProductResponse>> products(
            @RequestParam(required = false) Long categoryId) {
        return ApiResponse.success(catalogService.listVisibleProducts(categoryId));
    }

    @GetMapping("/products/{productId}")
    @Operation(summary = "查询卡种详情")
    public ApiResponse<ProductResponse> product(@PathVariable Long productId) {
        return ApiResponse.success(catalogService.getVisibleProduct(productId));
    }
}
