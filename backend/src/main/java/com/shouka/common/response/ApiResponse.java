package com.shouka.common.response;

import com.shouka.common.util.RequestIds;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

public record ApiResponse<T>(
        int code,
        String message,
        T data,
        String requestId,
        OffsetDateTime timestamp) {

    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(0, "success", data, RequestIds.current(), now());
    }

    public static <T> ApiResponse<T> error(int code, String message) {
        return new ApiResponse<>(code, message, null, RequestIds.current(), now());
    }

    private static OffsetDateTime now() {
        return OffsetDateTime.now(BUSINESS_ZONE_OFFSET);
    }
}

