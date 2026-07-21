package com.shouka.user.controller;

import com.shouka.common.response.ApiResponse;
import com.shouka.common.security.AuthenticatedUser;
import com.shouka.user.dto.UserDtos.PaymentAccountCreateRequest;
import com.shouka.user.dto.UserDtos.PaymentAccountResponse;
import com.shouka.user.service.PaymentAccountApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me/payment-accounts")
@Tag(name = "收款账户", description = "实名用户收款账户管理")
public class PaymentAccountController {

    private final PaymentAccountApplicationService paymentAccountService;

    public PaymentAccountController(PaymentAccountApplicationService paymentAccountService) {
        this.paymentAccountService = paymentAccountService;
    }

    @GetMapping
    @Operation(summary = "查询收款账户")
    public ApiResponse<List<PaymentAccountResponse>> list(
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ApiResponse.success(paymentAccountService.list(principal.userId()));
    }

    @PostMapping
    @Operation(summary = "新增收款账户")
    public ApiResponse<PaymentAccountResponse> create(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody PaymentAccountCreateRequest request) {
        return ApiResponse.success(paymentAccountService.create(principal.userId(), request));
    }

    @PatchMapping("/{accountId}/default")
    @Operation(summary = "设置默认收款账户")
    public ApiResponse<PaymentAccountResponse> setDefault(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long accountId) {
        return ApiResponse.success(paymentAccountService.setDefault(principal.userId(), accountId));
    }

    @DeleteMapping("/{accountId}")
    @Operation(summary = "删除收款账户")
    public ApiResponse<Void> delete(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long accountId) {
        paymentAccountService.delete(principal.userId(), accountId);
        return ApiResponse.success(null);
    }
}
