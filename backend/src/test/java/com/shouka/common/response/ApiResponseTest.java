package com.shouka.common.response;

import static org.assertj.core.api.Assertions.assertThat;

import com.shouka.common.util.RequestIds;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

class ApiResponseTest {

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void successResponseUsesRequestIdFromCurrentContext() {
        MDC.put(RequestIds.MDC_KEY, "test-request-001");

        ApiResponse<String> response = ApiResponse.success("ready");

        assertThat(response.code()).isZero();
        assertThat(response.message()).isEqualTo("success");
        assertThat(response.data()).isEqualTo("ready");
        assertThat(response.requestId()).isEqualTo("test-request-001");
        assertThat(response.timestamp().getOffset().getTotalSeconds()).isEqualTo(8 * 60 * 60);
    }
}

