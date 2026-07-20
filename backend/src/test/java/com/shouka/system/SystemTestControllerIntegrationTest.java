package com.shouka.system;

import static org.hamcrest.Matchers.hasLength;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shouka.ShoukaApplication;
import com.shouka.common.config.RequestIdFilter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = ShoukaApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SystemTestControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void flywayCreatesBaseRoles() {
        Integer roleCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM sys_role", Integer.class);
        org.assertj.core.api.Assertions.assertThat(roleCount).isEqualTo(7);
    }

    @Test
    void publicEndpointReturnsUnifiedResponseAndRequestId() throws Exception {
        mockMvc.perform(get("/api/v1/public/ping").header(RequestIdFilter.REQUEST_ID_HEADER, "stage01-request"))
                .andExpect(status().isOk())
                .andExpect(header().string(RequestIdFilter.REQUEST_ID_HEADER, "stage01-request"))
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("UP"))
                .andExpect(jsonPath("$.requestId").value("stage01-request"));
    }

    @Test
    void protectedEndpointRejectsAnonymousRequest() throws Exception {
        mockMvc.perform(get("/api/v1/protected/ping"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40100))
                .andExpect(jsonPath("$.requestId", hasLength(36)));
    }

    @Test
    void protectedEndpointAcceptsAuthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/v1/protected/ping").with(user("stage-user")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scope").value("AUTHENTICATED"));
    }

    @Test
    void adminEndpointRejectsUserWithoutPlatformAdminRole() throws Exception {
        mockMvc.perform(get("/api/v1/admin/test/permission")
                        .with(user("normal-user").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40300));
    }

    @Test
    void adminEndpointAcceptsPlatformAdminRole() throws Exception {
        mockMvc.perform(get("/api/v1/admin/test/permission")
                        .with(user("platform-admin")
                                .authorities(new SimpleGrantedAuthority("ROLE_PLATFORM_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scope").value("PLATFORM_ADMIN"));
    }

    @Test
    void businessExceptionUsesUnifiedErrorResponse() throws Exception {
        mockMvc.perform(get("/api/v1/public/errors/sample"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40000))
                .andExpect(jsonPath("$.message").value("示例请求未通过校验"))
                .andExpect(jsonPath("$.data").doesNotExist());
    }
}

