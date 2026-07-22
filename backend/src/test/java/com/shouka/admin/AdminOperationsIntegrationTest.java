package com.shouka.admin;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shouka.ShoukaApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = ShoukaApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminOperationsIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void isolatesAdminRolesAndExposesConsistentStatistics() throws Exception {
        mockMvc.perform(get("/api/v1/admin/statistics")
                        .with(user("platform").authorities(new SimpleGrantedAuthority("ROLE_PLATFORM_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.registeredUsers").isNumber())
                .andExpect(jsonPath("$.data.productRanking").isArray());

        mockMvc.perform(get("/api/v1/admin/statistics")
                        .with(user("risk").authorities(new SimpleGrantedAuthority("ROLE_RISK_AUDITOR"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/admin/risk-reviews")
                        .with(user("risk").authorities(new SimpleGrantedAuthority("ROLE_RISK_AUDITOR"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/admin/tickets")
                        .with(user("finance").authorities(new SimpleGrantedAuthority("ROLE_FINANCE_ADMIN"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/admin/tickets")
                        .with(user("support").authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER_SERVICE"))))
                .andExpect(status().isOk());
    }
}
