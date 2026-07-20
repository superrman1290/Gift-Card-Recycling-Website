package com.shouka.system.controller;

import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "基础验证", description = "第一阶段运行与权限验证接口")
public class SystemTestController {

    @GetMapping("/public/ping")
    @Operation(summary = "公开连通性测试")
    public ApiResponse<PingResult> publicPing() {
        return ApiResponse.success(new PingResult("shouka-backend", "UP", "PUBLIC"));
    }

    @GetMapping("/protected/ping")
    @Operation(summary = "认证连通性测试")
    public ApiResponse<PingResult> protectedPing() {
        return ApiResponse.success(new PingResult("shouka-backend", "UP", "AUTHENTICATED"));
    }

    @GetMapping("/admin/test/permission")
    @Operation(summary = "平台管理员权限测试")
    public ApiResponse<PingResult> permissionPing() {
        return ApiResponse.success(new PingResult("shouka-backend", "UP", "PLATFORM_ADMIN"));
    }

    @GetMapping("/public/errors/sample")
    @Operation(summary = "统一异常格式测试")
    public ApiResponse<Void> sampleError() {
        throw new BusinessException(ErrorCode.BAD_REQUEST, "示例请求未通过校验");
    }

    public record PingResult(String service, String status, String scope) {
    }
}

