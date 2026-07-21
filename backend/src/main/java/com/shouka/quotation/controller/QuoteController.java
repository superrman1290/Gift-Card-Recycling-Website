package com.shouka.quotation.controller;

import com.shouka.common.response.ApiResponse;
import com.shouka.common.security.AuthenticatedUser;
import com.shouka.quotation.dto.QuotationDtos.QuoteRequest;
import com.shouka.quotation.dto.QuotationDtos.QuoteResponse;
import com.shouka.quotation.service.QuoteApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/quotes")
@Tag(name = "卡券报价", description = "计算、缓存和查询限时报价")
public class QuoteController {

    private final QuoteApplicationService quoteService;

    public QuoteController(QuoteApplicationService quoteService) {
        this.quoteService = quoteService;
    }

    @PostMapping
    @Operation(summary = "获取卡券报价")
    public ApiResponse<QuoteResponse> create(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody QuoteRequest request) {
        return ApiResponse.success(quoteService.create(
                principal == null ? null : principal.userId(), request));
    }

    @GetMapping("/{quoteId}")
    @Operation(summary = "查询报价及有效状态")
    public ApiResponse<QuoteResponse> get(@PathVariable Long quoteId) {
        return ApiResponse.success(quoteService.get(quoteId));
    }
}
