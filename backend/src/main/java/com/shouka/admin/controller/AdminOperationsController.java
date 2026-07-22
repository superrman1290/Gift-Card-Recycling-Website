package com.shouka.admin.controller;

import com.shouka.admin.dto.AdminOperationsDtos.AdminUserResponse;
import com.shouka.admin.dto.AdminOperationsDtos.BlacklistRequest;
import com.shouka.admin.dto.AdminOperationsDtos.BlacklistResponse;
import com.shouka.admin.dto.AdminOperationsDtos.BlacklistUpdateRequest;
import com.shouka.admin.dto.AdminOperationsDtos.LogResponse;
import com.shouka.admin.dto.AdminOperationsDtos.SensitiveCardResponse;
import com.shouka.admin.dto.AdminOperationsDtos.SensitiveViewRequest;
import com.shouka.admin.dto.AdminOperationsDtos.StatisticsResponse;
import com.shouka.admin.dto.AdminOperationsDtos.TicketRequest;
import com.shouka.admin.dto.AdminOperationsDtos.TicketResponse;
import com.shouka.admin.dto.AdminOperationsDtos.TicketUpdateRequest;
import com.shouka.admin.service.AdminOperationsService;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.common.response.ApiResponse;
import com.shouka.common.response.PageResponse;
import com.shouka.common.security.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/admin")
public class AdminOperationsController {
    private final AdminOperationsService service;

    public AdminOperationsController(AdminOperationsService service) { this.service = service; }

    @GetMapping("/statistics")
    public ApiResponse<StatisticsResponse> statistics() { return ApiResponse.success(service.statistics()); }

    @GetMapping("/users")
    public ApiResponse<PageResponse<AdminUserResponse>> users(@RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") @Min(1) long page, @RequestParam(defaultValue = "20") @Min(1) @Max(100) long pageSize) {
        return ApiResponse.success(service.users(keyword, page, pageSize));
    }

    @GetMapping("/tickets")
    public ApiResponse<PageResponse<TicketResponse>> tickets(@RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") @Min(1) long page, @RequestParam(defaultValue = "20") @Min(1) @Max(100) long pageSize) {
        return ApiResponse.success(service.tickets(status, page, pageSize));
    }
    @PostMapping("/tickets")
    public ApiResponse<TicketResponse> createTicket(@AuthenticationPrincipal AuthenticatedUser principal, @Valid @RequestBody TicketRequest request, HttpServletRequest servletRequest) {
        return ApiResponse.success(service.createTicket(request, principal.userId(), requestId(servletRequest), servletRequest.getRemoteAddr()));
    }
    @PatchMapping("/tickets/{ticketId}")
    public ApiResponse<TicketResponse> updateTicket(@AuthenticationPrincipal AuthenticatedUser principal, @PathVariable Long ticketId, @Valid @RequestBody TicketUpdateRequest request, HttpServletRequest servletRequest) {
        return ApiResponse.success(service.updateTicket(ticketId, request, principal.userId(), requestId(servletRequest), servletRequest.getRemoteAddr()));
    }

    @GetMapping("/blacklists")
    public ApiResponse<PageResponse<BlacklistResponse>> blacklists(@RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") @Min(1) long page, @RequestParam(defaultValue = "20") @Min(1) @Max(100) long pageSize) {
        return ApiResponse.success(service.blacklists(status, page, pageSize));
    }
    @PostMapping("/blacklists")
    public ApiResponse<BlacklistResponse> createBlacklist(@AuthenticationPrincipal AuthenticatedUser principal, @Valid @RequestBody BlacklistRequest request, HttpServletRequest servletRequest) {
        return ApiResponse.success(service.createBlacklist(request, principal.userId(), requestId(servletRequest), servletRequest.getRemoteAddr()));
    }
    @PatchMapping("/blacklists/{id}")
    public ApiResponse<BlacklistResponse> updateBlacklist(@AuthenticationPrincipal AuthenticatedUser principal, @PathVariable Long id, @Valid @RequestBody BlacklistUpdateRequest request, HttpServletRequest servletRequest) {
        return ApiResponse.success(service.updateBlacklist(id, request, principal.userId(), requestId(servletRequest), servletRequest.getRemoteAddr()));
    }

    @GetMapping("/operation-logs")
    public ApiResponse<PageResponse<LogResponse>> operations(@RequestParam(defaultValue = "1") @Min(1) long page, @RequestParam(defaultValue = "20") @Min(1) @Max(100) long pageSize) {
        return ApiResponse.success(service.operations(page, pageSize));
    }
    @GetMapping("/audit-logs")
    public ApiResponse<PageResponse<LogResponse>> audits(@RequestParam(defaultValue = "1") @Min(1) long page, @RequestParam(defaultValue = "20") @Min(1) @Max(100) long pageSize) {
        return ApiResponse.success(service.audits(page, pageSize));
    }

    @PostMapping("/orders/cards/{cardId}/sensitive-view")
    public ApiResponse<SensitiveCardResponse> sensitiveView(@AuthenticationPrincipal AuthenticatedUser principal, @PathVariable Long cardId,
            @Valid @RequestBody SensitiveViewRequest request, HttpServletRequest servletRequest) {
        if (!request.confirmed()) throw new BusinessException(ErrorCode.BAD_REQUEST, "Second confirmation is required");
        return ApiResponse.success(service.viewSensitiveCard(cardId, request.reason(), principal.userId(), requestId(servletRequest), servletRequest.getRemoteAddr()));
    }

    @GetMapping("/exports/{dataset}")
    public ResponseEntity<String> export(@PathVariable String dataset) {
        return ResponseEntity.ok().contentType(new MediaType("text", "csv"))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(dataset + ".csv").build().toString())
                .body(service.export(dataset));
    }

    private String requestId(HttpServletRequest request) { return request.getHeader("X-Request-Id"); }
}
