package com.shouka.settlement;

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
import com.shouka.recoveryorder.InMemoryVerificationTaskPublisher;
import com.shouka.recoveryorder.RecoveryOrderTestConfiguration;
import com.shouka.recoveryorder.messaging.VerificationTaskMessage;
import com.shouka.recoveryorder.service.VerificationExecutionService;
import java.math.BigDecimal;
import java.util.List;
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
class SettlementInventoryIntegrationTest {
    private static final String USER_PASSWORD = "User@Test123";
    private static final String ADMIN_MOBILE = "13900000000";
    private static final String ADMIN_PASSWORD = "Admin@Test123";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private InMemoryVerificationTaskPublisher publisher;
    @Autowired private VerificationExecutionService executionService;

    @Test
    void completesIdempotentPaymentInventoryAndFailedPaymentRetry() throws Exception {
        String adminToken = login(ADMIN_MOBILE, ADMIN_PASSWORD);
        long productId = jdbcTemplate.queryForObject(
                "SELECT id FROM card_product WHERE code = 'JD_ECARD'", Long.class);

        String successToken = registerAndApprove(
                "13200132000", "settlement-success-user", "Settlement Success",
                "440101199004041234", adminToken);
        long successPaymentAccountId = createPaymentAccount(
                successToken, "Settlement Success", "settlement-success@example.com");
        JsonNode successOrder = createVerifiedOrder(
                successToken, productId, successPaymentAccountId,
                "settlement-order-success-001", "settlement-device-success",
                "198.51.100.61",
                List.of(
                        Map.of("cardNo", "7700000012345001", "cardPassword", "NORMAL-SETTLE-001", "faceValue", 100),
                        Map.of("cardNo", "7700000012345002", "cardPassword", "NORMAL-SETTLE-002", "faceValue", 100)),
                false, adminToken);
        long successOrderId = successOrder.get("id").asLong();

        JsonNode settlement = createSettlement(adminToken, successOrderId);
        long settlementId = settlement.get("id").asLong();
        assertThat(settlement.get("amount").decimalValue()).isEqualByComparingTo("188.00");

        JsonNode paid = pay(adminToken, settlementId, "settlement-payment-success-001");
        long successfulPaymentId = paid.get("latestPayment").get("id").asLong();
        assertThat(paid.get("status").asText()).isEqualTo("SUCCEEDED");
        assertThat(paid.get("latestPayment").get("status").asText()).isEqualTo("SUCCEEDED");
        assertThat(paid.get("inventoryCount").asLong()).isEqualTo(2);
        assertThat(paid.get("availableInventoryCount").asLong()).isEqualTo(2);

        pay(adminToken, settlementId, "settlement-payment-success-001");
        JsonNode replayWithNewKey = pay(adminToken, settlementId, "settlement-payment-success-002");
        assertThat(replayWithNewKey.get("latestPayment").get("id").asLong())
                .isEqualTo(successfulPaymentId);
        assertThat(count("SELECT COUNT(*) FROM payment_request WHERE settlement_id = ?", settlementId))
                .isEqualTo(1);
        assertThat(count("SELECT COUNT(*) FROM financial_transaction WHERE settlement_id = ?", settlementId))
                .isEqualTo(1);
        assertThat(amount("SELECT amount FROM financial_transaction WHERE settlement_id = ?", settlementId))
                .isEqualByComparingTo("188.00");
        assertThat(value("SELECT status FROM reconciliation_record WHERE settlement_id = ?", settlementId))
                .isEqualTo("MATCHED");
        assertThat(amount("SELECT SUM(acquisition_cost) FROM card_inventory WHERE order_id = ?", successOrderId))
                .isEqualByComparingTo("188.00");
        assertThat(value("SELECT status FROM recovery_order WHERE id = ?", successOrderId))
                .isEqualTo("COMPLETED");

        mockMvc.perform(get("/api/v1/users/me/orders/{orderId}/settlement", successOrderId)
                        .header("Authorization", bearer(successToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUCCEEDED"))
                .andExpect(jsonPath("$.data.latestPayment.id").value(successfulPaymentId))
                .andExpect(jsonPath("$.data.reconciliation.status").value("MATCHED"));
        mockMvc.perform(get("/api/v1/admin/reconciliations")
                        .param("status", "MATCHED")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));

        JsonNode inventoryPage = responseData(mockMvc.perform(get("/api/v1/admin/inventory")
                        .param("orderId", String.valueOf(successOrderId))
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2))
                .andReturn());
        long inventoryId = inventoryPage.get("records").get(0).get("id").asLong();
        mockMvc.perform(patch("/api/v1/admin/inventory/{inventoryId}/status", inventoryId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "SOLD", "remark", "integration sale"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SOLD"));
        mockMvc.perform(patch("/api/v1/admin/inventory/{inventoryId}/status", inventoryId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "AVAILABLE", "remark", "invalid rollback"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40920));

        String retryToken = registerAndApprove(
                "13100131000", "settlement-retry-user", "Settlement Retry",
                "440101199005051234", adminToken);
        long retryPaymentAccountId = createPaymentAccount(
                retryToken, "Settlement Retry", "settlement-retry@example.com");
        JsonNode retryOrder = createVerifiedOrder(
                retryToken, productId, retryPaymentAccountId,
                "settlement-order-retry-001", "settlement-device-retry",
                "198.51.100.62",
                List.of(Map.of(
                        "cardNo", "7700000012345003", "cardPassword", "NORMAL-SETTLE-003", "faceValue", 100)),
                true, adminToken);
        long retryOrderId = retryOrder.get("id").asLong();
        long retrySettlementId = createSettlement(adminToken, retryOrderId).get("id").asLong();

        JsonNode failed = pay(adminToken, retrySettlementId, "MOCK_FAIL-settlement-001");
        long failedPaymentId = failed.get("latestPayment").get("id").asLong();
        assertThat(failed.get("status").asText()).isEqualTo("FAILED");
        assertThat(failed.get("latestPayment").get("failureCode").asText())
                .isEqualTo("MOCK_PAYMENT_DECLINED");
        JsonNode failedReplay = pay(adminToken, retrySettlementId, "MOCK_FAIL-settlement-001");
        assertThat(failedReplay.get("latestPayment").get("id").asLong()).isEqualTo(failedPaymentId);
        assertThat(count("SELECT COUNT(*) FROM payment_request WHERE settlement_id = ?", retrySettlementId))
                .isEqualTo(1);

        JsonNode retried = pay(adminToken, retrySettlementId, "settlement-payment-retry-001");
        assertThat(retried.get("status").asText()).isEqualTo("SUCCEEDED");
        assertThat(retried.has("failureCode")).isFalse();
        assertThat(retried.has("failureReason")).isFalse();
        assertThat(retried.get("latestPayment").get("id").asLong()).isNotEqualTo(failedPaymentId);
        assertThat(count("SELECT COUNT(*) FROM payment_request WHERE settlement_id = ?", retrySettlementId))
                .isEqualTo(2);
        assertThat(count(
                "SELECT COUNT(*) FROM payment_request WHERE settlement_id = ? AND status = 'SUCCEEDED'",
                retrySettlementId)).isEqualTo(1);
        assertThat(count("SELECT COUNT(*) FROM card_inventory WHERE order_id = ?", retryOrderId))
                .isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT failure_code FROM settlement_order WHERE id = ?",
                String.class, retrySettlementId)).isNull();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT failure_reason FROM settlement_order WHERE id = ?",
                String.class, retrySettlementId)).isNull();
        assertThat(value("SELECT status FROM recovery_order WHERE id = ?", retryOrderId))
                .isEqualTo("COMPLETED");
    }

    private JsonNode createVerifiedOrder(
            String token,
            long productId,
            long paymentAccountId,
            String orderKey,
            String deviceId,
            String remoteAddress,
            List<Map<String, Object>> cards,
            boolean verifyBeforeSettlementCheck,
            String adminToken) throws Exception {
        publisher.clear();
        JsonNode quote = responseData(mockMvc.perform(post("/api/v1/quotes")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "cardProductId", productId,
                                "faceValue", 100,
                                "quantity", cards.size()))))
                .andExpect(status().isOk())
                .andReturn());
        JsonNode order = responseData(mockMvc.perform(post("/api/v1/users/me/orders")
                        .with(request -> {
                            request.setRemoteAddr(remoteAddress);
                            return request;
                        })
                        .header("X-Device-Id", deviceId)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "quoteId", quote.get("quoteId").asLong(),
                                "cardProductId", productId,
                                "cards", cards,
                                "paymentAccountId", paymentAccountId,
                                "sourceType", "PERSONAL_PURCHASE",
                                "idempotencyKey", orderKey))))
                .andExpect(status().isOk())
                .andReturn());
        long orderId = order.get("id").asLong();
        List<VerificationTaskMessage> messages = List.copyOf(publisher.messages());
        if (!verifyBeforeSettlementCheck) {
            mockMvc.perform(post("/api/v1/admin/settlements")
                            .header("Authorization", bearer(adminToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("orderId", orderId))))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value(40918));
        }
        messages.forEach(executionService::consume);
        assertThat(value("SELECT status FROM recovery_order WHERE id = ?", orderId)).isEqualTo("VERIFIED");
        assertThat(value("SELECT status FROM risk_review WHERE order_id = ?", orderId))
                .isEqualTo("AUTO_APPROVED");
        return order;
    }

    private JsonNode createSettlement(String adminToken, long orderId) throws Exception {
        return responseData(mockMvc.perform(post("/api/v1/admin/settlements")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("orderId", orderId))))
                .andExpect(status().isOk())
                .andReturn());
    }

    private JsonNode pay(String adminToken, long settlementId, String idempotencyKey) throws Exception {
        return responseData(mockMvc.perform(post("/api/v1/admin/settlements/{settlementId}/payments", settlementId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("idempotencyKey", idempotencyKey))))
                .andExpect(status().isOk())
                .andReturn());
    }

    private String registerAndApprove(
            String mobile,
            String nickname,
            String realName,
            String idCardNo,
            String adminToken) throws Exception {
        mockMvc.perform(post("/api/v1/auth/sms/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("mobile", mobile))))
                .andExpect(status().isOk());
        String token = responseData(mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "mobile", mobile,
                                "smsCode", "246810",
                                "password", USER_PASSWORD,
                                "nickname", nickname))))
                .andExpect(status().isOk())
                .andReturn()).get("accessToken").asText();
        JsonNode identity = responseData(mockMvc.perform(post("/api/v1/users/me/identity")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("realName", realName, "idCardNo", idCardNo))))
                .andExpect(status().isOk())
                .andReturn());
        mockMvc.perform(patch("/api/v1/admin/identity-verifications/{id}", identity.get("id").asLong())
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("result", "APPROVED", "remark", "settlement integration"))))
                .andExpect(status().isOk());
        return token;
    }

    private long createPaymentAccount(String token, String accountName, String accountNo) throws Exception {
        return responseData(mockMvc.perform(post("/api/v1/users/me/payment-accounts")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "accountType", "ALIPAY",
                                "accountName", accountName,
                                "accountNo", accountNo))))
                .andExpect(status().isOk())
                .andReturn()).get("id").asLong();
    }

    private String login(String mobile, String password) throws Exception {
        return responseData(mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("mobile", mobile, "password", password))))
                .andExpect(status().isOk())
                .andReturn()).get("accessToken").asText();
    }

    private long count(String sql, long id) {
        Number result = jdbcTemplate.queryForObject(sql, Number.class, id);
        return result == null ? 0 : result.longValue();
    }

    private String value(String sql, long id) {
        return jdbcTemplate.queryForObject(sql, String.class, id);
    }

    private BigDecimal amount(String sql, long id) {
        return jdbcTemplate.queryForObject(sql, BigDecimal.class, id);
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
