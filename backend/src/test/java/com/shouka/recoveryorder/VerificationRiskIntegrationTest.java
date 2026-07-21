package com.shouka.recoveryorder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shouka.ShoukaApplication;
import com.shouka.auth.AuthTestConfiguration;
import com.shouka.quotation.QuotationTestConfiguration;
import com.shouka.recoveryorder.messaging.VerificationTaskMessage;
import com.shouka.recoveryorder.service.VerificationExecutionService;
import java.util.Map;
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
@Import({
        AuthTestConfiguration.class,
        QuotationTestConfiguration.class,
        RecoveryOrderTestConfiguration.class
})
class VerificationRiskIntegrationTest {
    private static final String USER_MOBILE = "13300133000";
    private static final String USER_PASSWORD = "User@Test123";
    private static final String ADMIN_MOBILE = "13900000000";
    private static final String ADMIN_PASSWORD = "Admin@Test123";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private InMemoryVerificationTaskPublisher publisher;
    @Autowired private VerificationExecutionService executionService;

    @Test
    void completesRiskFreezeAppealApprovalAndIdempotentVerification() throws Exception {
        publisher.clear();
        String userToken = registerAndApprove();
        String adminToken = login(ADMIN_MOBILE, ADMIN_PASSWORD);
        long paymentId = createPayment(userToken);
        long productId = jdbcTemplate.queryForObject(
                "SELECT id FROM card_product WHERE code = 'JD_ECARD'", Long.class);

        JsonNode contextSeedOrder = createOrder(
                userToken, productId, paymentId, "risk-context-seed-001",
                "8800000012345000", "NORMAL-CONTEXT-SEED");
        long contextSeedOrderId = contextSeedOrder.get("id").asLong();
        long adminId = jdbcTemplate.queryForObject(
                "SELECT id FROM sys_user WHERE mobile = ?", Long.class, ADMIN_MOBILE);
        jdbcTemplate.update(
                "UPDATE recovery_order SET user_id = ? WHERE id = ?", adminId, contextSeedOrderId);
        publisher.clear();

        JsonNode riskOrder = createOrder(
                userToken, productId, paymentId, "risk-order-001",
                "8800000012345001", "NORMAL-RISK-CARD");
        long riskOrderId = riskOrder.get("id").asLong();
        VerificationTaskMessage riskMessage = publisher.messages().get(0);
        jdbcTemplate.update(
                "UPDATE recovery_order SET estimated_amount = 1500.00 WHERE id = ?", riskOrderId);

        executionService.consume(riskMessage);
        executionService.consume(riskMessage);
        assertThat(value("SELECT status FROM recovery_order WHERE id = ?", riskOrderId)).isEqualTo("RISK_REVIEWING");
        assertThat(value("SELECT status FROM card_verify_task WHERE order_id = ?", riskOrderId)).isEqualTo("RISK_HOLD");
        assertThat(number("SELECT COUNT(*) FROM card_verify_record WHERE order_id = ?", riskOrderId)).isZero();
        long reviewId = jdbcTemplate.queryForObject(
                "SELECT id FROM risk_review WHERE order_id = ?", Long.class, riskOrderId);
        assertThat(value("SELECT status FROM risk_review WHERE id = ?", reviewId)).isEqualTo("PENDING");
        assertThat(number("SELECT COUNT(*) FROM risk_rule_hit WHERE risk_review_id = ?", reviewId)).isPositive();
        assertThat(number(
                "SELECT COUNT(*) FROM risk_rule_hit WHERE risk_review_id = ? "
                        + "AND rule_code = 'SAME_DEVICE_MULTIPLE_ACCOUNTS'", reviewId)).isEqualTo(1);
        assertThat(number(
                "SELECT COUNT(*) FROM risk_rule_hit WHERE risk_review_id = ? "
                        + "AND rule_code = 'SAME_IP_MULTIPLE_ACCOUNTS'", reviewId)).isEqualTo(1);

        mockMvc.perform(get("/api/v1/admin/risk-reviews/{reviewId}", reviewId)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.riskLevel").value("HIGH"))
                .andExpect(jsonPath("$.data.hits[0].ruleCode").value("NEW_USER_LARGE_ORDER"));
        mockMvc.perform(patch("/api/v1/admin/risk-reviews/{reviewId}", reviewId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("result", "FROZEN", "remark", "需要用户补充说明"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("FROZEN"));
        assertThat(value("SELECT status FROM recovery_order WHERE id = ?", riskOrderId)).isEqualTo("FROZEN");

        JsonNode appeal = responseData(mockMvc.perform(post("/api/v1/users/me/orders/{orderId}/appeal", riskOrderId)
                        .header("Authorization", bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("reason", "卡券为本人正常购买，请重新审核"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andReturn());
        assertThat(value("SELECT status FROM recovery_order WHERE id = ?", riskOrderId)).isEqualTo("APPEALING");

        mockMvc.perform(patch("/api/v1/admin/appeals/{appealId}", appeal.get("id").asLong())
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("result", "APPROVED", "remark", "申诉材料有效"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.result").value("APPROVED"));
        assertThat(value("SELECT status FROM recovery_order WHERE id = ?", riskOrderId)).isEqualTo("RISK_REVIEWING");
        assertThat(value("SELECT status FROM risk_review WHERE id = ?", reviewId)).isEqualTo("PENDING");

        int publishedBeforeApproval = publisher.messages().size();
        mockMvc.perform(patch("/api/v1/admin/risk-reviews/{reviewId}", reviewId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("result", "APPROVED", "remark", "人工复核通过"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));
        assertThat(publisher.messages()).hasSize(publishedBeforeApproval + 1);
        VerificationTaskMessage republished = publisher.messages().get(publisher.messages().size() - 1);
        executionService.consume(republished);
        executionService.consume(republished);

        assertThat(value("SELECT status FROM recovery_order WHERE id = ?", riskOrderId)).isEqualTo("VERIFIED");
        assertThat(value("SELECT status FROM card_verify_task WHERE order_id = ?", riskOrderId)).isEqualTo("SUCCEEDED");
        assertThat(number("SELECT consume_attempts FROM card_verify_task WHERE order_id = ?", riskOrderId)).isEqualTo(1);
        assertThat(number("SELECT COUNT(*) FROM card_verify_record WHERE order_id = ?", riskOrderId)).isEqualTo(1);
        assertThat(number("SELECT COUNT(*) FROM order_status_history WHERE order_id = ?", riskOrderId)).isGreaterThanOrEqualTo(7);

        jdbcTemplate.update(
                "UPDATE recovery_order SET user_id = ?, submission_ip_hash = NULL, "
                        + "device_fingerprint_hash = NULL WHERE id = ?",
                riskOrder.get("userId").asLong(), contextSeedOrderId);

        JsonNode deadOrder = createOrder(
                userToken, productId, paymentId, "dead-order-001",
                "8800000012345002", "MOCK_SYSTEM_ERROR");
        long deadOrderId = deadOrder.get("id").asLong();
        VerificationTaskMessage deadMessage = publisher.messages().get(publisher.messages().size() - 1);
        executionService.consume(deadMessage);
        executionService.consume(deadMessage);
        assertThat(value("SELECT status FROM card_verify_task WHERE order_id = ?", deadOrderId)).isEqualTo("DEAD");
        assertThat(number("SELECT consume_attempts FROM card_verify_task WHERE order_id = ?", deadOrderId)).isEqualTo(3);
        assertThat(number("SELECT COUNT(*) FROM card_verify_record WHERE order_id = ?", deadOrderId)).isEqualTo(3);
        assertThat(value("SELECT status FROM recovery_order WHERE id = ?", deadOrderId)).isEqualTo("VERIFY_FAILED");

        mockMvc.perform(get("/api/v1/admin/verification-tasks")
                        .param("status", "DEAD")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1));
    }

    private String registerAndApprove() throws Exception {
        mockMvc.perform(post("/api/v1/auth/sms/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("mobile", USER_MOBILE))))
                .andExpect(status().isOk());
        JsonNode registration = responseData(mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("mobile", USER_MOBILE, "smsCode", "246810",
                                "password", USER_PASSWORD, "nickname", "risk-user"))))
                .andExpect(status().isOk()).andReturn());
        String token = registration.get("accessToken").asText();
        JsonNode identity = responseData(mockMvc.perform(post("/api/v1/users/me/identity")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("realName", "Risk User", "idCardNo", "440101199003031234"))))
                .andExpect(status().isOk()).andReturn());
        String adminToken = login(ADMIN_MOBILE, ADMIN_PASSWORD);
        mockMvc.perform(patch("/api/v1/admin/identity-verifications/{id}", identity.get("id").asLong())
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("result", "APPROVED", "remark", "risk integration"))))
                .andExpect(status().isOk());
        return token;
    }

    private long createPayment(String token) throws Exception {
        return responseData(mockMvc.perform(post("/api/v1/users/me/payment-accounts")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("accountType", "ALIPAY", "accountName", "Risk User",
                                "accountNo", "risk-user@example.com"))))
                .andExpect(status().isOk()).andReturn()).get("id").asLong();
    }

    private JsonNode createOrder(
            String token, long productId, long paymentId, String idempotencyKey,
            String cardNo, String cardPassword) throws Exception {
        JsonNode quote = responseData(mockMvc.perform(post("/api/v1/quotes")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("cardProductId", productId, "faceValue", 100, "quantity", 1))))
                .andExpect(status().isOk()).andReturn());
        return responseData(mockMvc.perform(post("/api/v1/users/me/orders")
                        .with(request -> {
                            request.setRemoteAddr("198.51.100.10");
                            return request;
                        })
                        .header("X-Device-Id", "integration-risk-device")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "quoteId", quote.get("quoteId").asLong(),
                                "cardProductId", productId,
                                "cards", java.util.List.of(Map.of(
                                        "cardNo", cardNo, "cardPassword", cardPassword, "faceValue", 100)),
                                "paymentAccountId", paymentId,
                                "sourceType", "PERSONAL_PURCHASE",
                                "idempotencyKey", idempotencyKey))))
                .andExpect(status().isOk()).andReturn());
    }

    private String login(String mobile, String password) throws Exception {
        return responseData(mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("mobile", mobile, "password", password))))
                .andExpect(status().isOk()).andReturn()).get("accessToken").asText();
    }

    private String value(String sql, long id) {
        return jdbcTemplate.queryForObject(sql, String.class, id);
    }

    private long number(String sql, long id) {
        Number value = jdbcTemplate.queryForObject(sql, Number.class, id);
        return value == null ? 0 : value.longValue();
    }

    private JsonNode responseData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsByteArray()).get("data");
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
