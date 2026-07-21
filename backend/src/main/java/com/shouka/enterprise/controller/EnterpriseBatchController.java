package com.shouka.enterprise.controller;

import com.shouka.common.response.ApiResponse;
import com.shouka.common.response.PageResponse;
import com.shouka.common.security.AuthenticatedUser;
import com.shouka.enterprise.dto.EnterpriseDtos.BatchCreateRequest;
import com.shouka.enterprise.dto.EnterpriseDtos.BatchQuoteRequest;
import com.shouka.enterprise.dto.EnterpriseDtos.BatchQuoteResponse;
import com.shouka.enterprise.dto.EnterpriseDtos.BatchResponse;
import com.shouka.enterprise.service.EnterpriseAccessService;
import com.shouka.enterprise.service.EnterpriseBatchApplicationService;
import com.shouka.enterprise.service.EnterpriseBatchPricingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Validated
@RestController
@RequestMapping("/api/v1/enterprise")
@Tag(name = "企业批量业务", description = "批量报价、文件导入、批次查询和交易导出")
public class EnterpriseBatchController {
    private final EnterpriseBatchApplicationService batchService;
    private final EnterpriseBatchPricingService pricingService;
    private final EnterpriseAccessService accessService;

    public EnterpriseBatchController(EnterpriseBatchApplicationService batchService,
            EnterpriseBatchPricingService pricingService, EnterpriseAccessService accessService) {
        this.batchService = batchService;
        this.pricingService = pricingService;
        this.accessService = accessService;
    }

    @PostMapping("/quotes")
    @Operation(summary = "企业批量报价")
    public ApiResponse<BatchQuoteResponse> quote(@AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody BatchQuoteRequest request) {
        accessService.requireApprovedMember(user.userId());
        return ApiResponse.success(pricingService.quote(request));
    }

    @PostMapping("/batches")
    @Operation(summary = "JSON 批量提交")
    public ApiResponse<BatchResponse> create(@AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody BatchCreateRequest request) {
        return ApiResponse.success(batchService.createForUser(user.userId(), request));
    }

    @PostMapping(value = "/batches/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "CSV 或 Excel 批量导入")
    public ApiResponse<BatchResponse> importFile(@AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam @NotBlank String batchNo, @RequestParam @NotBlank String idempotencyKey,
            @RequestPart MultipartFile file) throws IOException {
        return ApiResponse.success(batchService.importFile(user.userId(), batchNo, idempotencyKey,
                file.getOriginalFilename(), file.getBytes()));
    }

    @GetMapping("/batches")
    public ApiResponse<PageResponse<BatchResponse>> list(@AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) long pageSize) {
        return ApiResponse.success(batchService.list(user.userId(), page, pageSize));
    }

    @GetMapping("/batches/{batchId}")
    public ApiResponse<BatchResponse> get(@AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long batchId) {
        return ApiResponse.success(batchService.get(user.userId(), batchId));
    }

    @GetMapping("/transactions/export")
    @Operation(summary = "导出企业交易明细")
    public ResponseEntity<byte[]> export(@AuthenticationPrincipal AuthenticatedUser user) {
        byte[] content = batchService.exportCsv(user.userId()).getBytes(StandardCharsets.UTF_8);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv", StandardCharsets.UTF_8));
        headers.setContentDisposition(ContentDisposition.attachment().filename("enterprise-transactions.csv").build());
        return ResponseEntity.ok().headers(headers).body(content);
    }
}
