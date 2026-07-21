package com.shouka.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shouka.ShoukaApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(classes = ShoukaApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(AuthTestConfiguration.class)
class AuthUserIntegrationTest {

    private static final String USER_MOBILE = "13800138000";
    private static final String USER_PASSWORD = "Example@123";
    private static final String ADMIN_MOBILE = "13900000000";
    private static final String ADMIN_PASSWORD = "Admin@Test123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void completesRegistrationIdentityPaymentAndTokenLifecycle() throws Exception {
        mockMvc.perform(post("/api/v1/auth/sms/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("mobile", USER_MOBILE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.expiresInSeconds").value(300));

        JsonNode registration = responseData(mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"mobile":"13800138000","smsCode":"246810","password":"Example@123","nickname":"阶段二用户"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.roles[0]").value("USER"))
                .andReturn());
        String userAccessToken = registration.get("accessToken").asText();
        String userRefreshToken = registration.get("refreshToken").asText();

        String storedPassword = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM sys_user WHERE mobile = ?", String.class, USER_MOBILE);
        assertThat(storedPassword).startsWith("$2").isNotEqualTo(USER_PASSWORD);

        mockMvc.perform(get("/api/v1/users/me").header("Authorization", bearer(userAccessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mobile").value("138****8000"))
                .andExpect(jsonPath("$.data.identityStatus").value("NOT_SUBMITTED"));

        mockMvc.perform(get("/api/v1/users/me/submission-eligibility")
                        .header("Authorization", bearer(userAccessToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40302));

        JsonNode identity = responseData(mockMvc.perform(post("/api/v1/users/me/identity")
                        .header("Authorization", bearer(userAccessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"realName":"张三","idCardNo":"440101199001011234"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.idCardNo").value("440***********1234"))
                .andReturn());

        String storedIdCard = jdbcTemplate.queryForObject(
                "SELECT id_card_no_encrypted FROM user_identity_verification WHERE user_id = ?",
                String.class,
                identity.get("userId").asLong());
        assertThat(storedIdCard).doesNotContain("440101199001011234");

        JsonNode adminLogin = responseData(mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(ADMIN_MOBILE, ADMIN_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.roles[0]").value("PLATFORM_ADMIN"))
                .andReturn());
        String adminAccessToken = adminLogin.get("accessToken").asText();

        mockMvc.perform(get("/api/v1/admin/identity-verifications")
                        .header("Authorization", bearer(userAccessToken)))
                .andExpect(status().isForbidden());

        long verificationId = identity.get("id").asLong();
        mockMvc.perform(patch("/api/v1/admin/identity-verifications/{id}", verificationId)
                        .header("Authorization", bearer(adminAccessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"result\":\"APPROVED\",\"remark\":\"资料一致\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));

        mockMvc.perform(get("/api/v1/users/me/submission-eligibility")
                        .header("Authorization", bearer(userAccessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.eligible").value(true));

        mockMvc.perform(post("/api/v1/users/me/payment-accounts")
                        .header("Authorization", bearer(userAccessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountType\":\"ALIPAY\",\"accountName\":\"李四\",\"accountNo\":\"user@example.com\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40002));

        mockMvc.perform(post("/api/v1/users/me/payment-accounts")
                        .header("Authorization", bearer(userAccessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountType\":\"ALIPAY\",\"accountName\":\"张三\",\"accountNo\":\"user@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accountNo").value("use*********.com"))
                .andExpect(jsonPath("$.data.defaultAccount").value(true));

        String storedAccount = jdbcTemplate.queryForObject(
                "SELECT account_no_encrypted FROM user_payment_account WHERE user_id = ?",
                String.class,
                identity.get("userId").asLong());
        assertThat(storedAccount).doesNotContain("user@example.com");

        JsonNode refreshed = responseData(mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("refreshToken", userRefreshToken)))
                .andExpect(status().isOk())
                .andReturn());
        String refreshedAccessToken = refreshed.get("accessToken").asText();
        String refreshedRefreshToken = refreshed.get("refreshToken").asText();
        assertThat(refreshedRefreshToken).isNotEqualTo(userRefreshToken);

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("refreshToken", userRefreshToken)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40102));

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", bearer(refreshedAccessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("refreshToken", refreshedRefreshToken)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/users/me").header("Authorization", bearer(refreshedAccessToken)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40102));
    }

    @Test
    void locksLoginAfterConfiguredFailures() throws Exception {
        for (int attempt = 0; attempt < 5; attempt++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson("13700137000", "WrongPassword1")))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value(40101));
        }
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("13700137000", "WrongPassword1")))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value(42901));
    }

    private JsonNode responseData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsByteArray()).get("data");
    }

    private String json(String key, String value) throws Exception {
        return objectMapper.writeValueAsString(java.util.Map.of(key, value));
    }

    private String loginJson(String mobile, String password) throws Exception {
        return objectMapper.writeValueAsString(java.util.Map.of("mobile", mobile, "password", password));
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
