package com.shouka.enterprise.controller;

import com.shouka.common.response.ApiResponse;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.enterprise.dto.EnterpriseDtos.BatchCreateRequest;
import com.shouka.enterprise.dto.EnterpriseDtos.BatchResponse;
import com.shouka.enterprise.security.EnterpriseApiPrincipal;
import com.shouka.enterprise.service.EnterpriseBatchApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/open/enterprise")
@Tag(name = "企业开放 API", description = "HMAC-SHA256 签名保护的企业批量提交接口")
public class OpenEnterpriseController {
    private final EnterpriseBatchApplicationService batchService;

    public OpenEnterpriseController(EnterpriseBatchApplicationService batchService) {
        this.batchService = batchService;
    }

    @PostMapping("/batches")
    @Operation(summary = "通过开放 API 批量提交卡券")
    public ApiResponse<BatchResponse> create(@AuthenticationPrincipal EnterpriseApiPrincipal principal,
            @RequestHeader("X-Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody BatchCreateRequest request) {
        if (!idempotencyKey.equals(request.idempotencyKey())) {
            throw new BusinessException(ErrorCode.ENTERPRISE_BATCH_CONFLICT,
                    "请求头与请求体的幂等键不一致");
        }
        return ApiResponse.success(batchService.createForApi(principal.enterpriseId(), request));
    }
}
