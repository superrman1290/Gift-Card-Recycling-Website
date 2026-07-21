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
import com.shouka.common.encryption.SensitiveDataCipher;
import com.shouka.quotation.QuotationTestConfiguration;
import com.shouka.quotation.service.QuoteCache;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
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
class RecoveryOrderIntegrationTest {

    private static final String USER_MOBILE = "13500135000";
    private static final String OTHER_MOBILE = "13400134000";
    private static final String USER_PASSWORD = "User@Test123";
    private static final String ADMIN_MOBILE = "13900000000";
    private static final String ADMIN_PASSWORD = "Admin@Test123";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private QuoteCache quoteCache;
    @Autowired
    private SensitiveDataCipher cipher;
    @Autowired
    private InMemoryVerificationTaskPublisher publisher;

    @Test
    void completesEncryptedIdempotentOrderSubmissionAndMaskedQueries() throws Exception {
        publisher.clear();
        mockMvc.perform(post("/api/v1/users/me/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());

        String userToken = register(USER_MOBILE, "order-user");
        JsonNode identity = responseData(mockMvc.perform(post("/api/v1/users/me/identity")
                        .header("Authorization", bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "realName", "Order User",
                                "idCardNo", "440101199002021234"))))
                .andExpect(status().isOk())
                .andReturn());
        String adminToken = login(ADMIN_MOBILE, ADMIN_PASSWORD);
        mockMvc.perform(patch("/api/v1/admin/identity-verifications/{id}", identity.get("id").asLong())
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("result", "APPROVED", "remark", "Order integration test"))))
                .andExpect(status().isOk());
        JsonNode payment = responseData(mockMvc.perform(post("/api/v1/users/me/payment-accounts")
                        .header("Authorization", bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "accountType", "ALIPAY",
                                "accountName", "Order User",
                                "accountNo", "order-user@example.com"))))
                .andExpect(status().isOk())
                .andReturn());

        Long productId = jdbcTemplate.queryForObject(
                "SELECT id FROM card_product WHERE code = 'JD_ECARD'", Long.class);
        JsonNode quote = createQuote(userToken, productId, 2);
        String orderRequest = orderJson(
                quote.get("quoteId").asLong(),
                productId,
                payment.get("id").asLong(),
                "order-integration-001",
                List.of(
                        card("6214-0000-1234-5678", "PASS-ONE-1234"),
                        card("6214-0000-1234-5679", "PASS-TWO-5678")));

        JsonNode order = responseData(mockMvc.perform(post("/api/v1/users/me/orders")
                        .header("Authorization", bearer(userToken))
                        .header("X-Request-Id", "stage04-order-request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.data.quantity").value(2))
                .andExpect(jsonPath("$.data.totalFaceValue").value(200.00))
                .andExpect(jsonPath("$.data.estimatedAmount").value(188.00))
                .andExpect(jsonPath("$.data.cards[0].cardNoMasked").value("6214 **** **** 5678"))
                .andExpect(jsonPath("$.data.cards[0].cardPasswordMasked").value("**** **** **** ****"))
                .andExpect(jsonPath("$.data.cards[0].verificationTaskStatus").value("PUBLISHED"))
                .andExpect(jsonPath("$.data.statusHistory[0].requestId").value("stage04-order-request"))
                .andReturn());
        long orderId = order.get("id").asLong();

        assertThat(publisher.messages()).hasSize(2);
        assertThat(publisher.messages().get(0).encryptedCardNo()).doesNotContain("6214000012345678");
        assertThat(publisher.messages().get(0).encryptedCardPassword()).doesNotContain("PASS-ONE-1234");
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM recovery_order", Long.class)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM recovery_order_card", Long.class)).isEqualTo(2);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM card_verify_task", Long.class)).isEqualTo(2);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM order_status_history", Long.class)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM idempotency_record", Long.class)).isEqualTo(1);
        String encryptedCardNo = jdbcTemplate.queryForObject(
                "SELECT card_no_encrypted FROM recovery_order_card ORDER BY id LIMIT 1", String.class);
        String encryptedPassword = jdbcTemplate.queryForObject(
                "SELECT card_password_encrypted FROM recovery_order_card ORDER BY id LIMIT 1", String.class);
        String cardHash = jdbcTemplate.queryForObject(
                "SELECT card_no_hash FROM recovery_order_card ORDER BY id LIMIT 1", String.class);
        assertThat(encryptedCardNo).doesNotContain("6214000012345678");
        assertThat(encryptedPassword).doesNotContain("PASS-ONE-1234");
        assertThat(cipher.decrypt(encryptedCardNo)).isEqualTo("6214000012345678");
        assertThat(cipher.decrypt(encryptedPassword)).isEqualTo("PASS-ONE-1234");
        assertThat(cardHash).hasSize(64);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT status FROM card_quote WHERE id = ?", String.class, quote.get("quoteId").asLong()))
                .isEqualTo("CONSUMED");

        mockMvc.perform(post("/api/v1/users/me/orders")
                        .header("Authorization", bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(orderId));
        assertThat(publisher.messages()).hasSize(2);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM recovery_order", Long.class)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM card_verify_task", Long.class)).isEqualTo(2);

        String changedRequest = orderJson(
                quote.get("quoteId").asLong(), productId, payment.get("id").asLong(),
                "order-integration-001",
                List.of(card("6214-0000-1234-5680", "CHANGED-ONE"), card("6214-0000-1234-5681", "CHANGED-TWO")));
        mockMvc.perform(post("/api/v1/users/me/orders")
                        .header("Authorization", bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(changedRequest))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40911));

        mockMvc.perform(get("/api/v1/users/me/orders")
                        .header("Authorization", bearer(userToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].id").value(orderId));
        mockMvc.perform(get("/api/v1/admin/orders")
                        .header("Authorization", bearer(userToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/orders")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1));
        MvcResult adminDetail = mockMvc.perform(get("/api/v1/admin/orders/{orderId}", orderId)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cards[0].cardPasswordMasked").value("**** **** **** ****"))
                .andReturn();
        assertThat(adminDetail.getResponse().getContentAsString()).doesNotContain("6214000012345678");
        assertThat(adminDetail.getResponse().getContentAsString()).doesNotContain("PASS-ONE-1234");

        String otherToken = register(OTHER_MOBILE, "other-order-user");
        mockMvc.perform(get("/api/v1/users/me/orders/{orderId}", orderId)
                        .header("Authorization", bearer(otherToken)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(40408));

        JsonNode ineligibleQuote = createQuote(null, productId, 1);
        mockMvc.perform(post("/api/v1/users/me/orders")
                        .header("Authorization", bearer(otherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderJson(
                                ineligibleQuote.get("quoteId").asLong(), productId, payment.get("id").asLong(),
                                "order-ineligible-001", List.of(card("7000000012340001", "INELIGIBLE")))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40302));

        JsonNode duplicateQuote = createQuote(userToken, productId, 1);
        mockMvc.perform(post("/api/v1/users/me/orders")
                        .header("Authorization", bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderJson(
                                duplicateQuote.get("quoteId").asLong(), productId, payment.get("id").asLong(),
                                "order-duplicate-card-001", List.of(card("6214000012345678", "ANOTHER-PASSWORD")))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40910));

        JsonNode expiredQuote = createQuote(userToken, productId, 1);
        jdbcTemplate.update(
                "UPDATE card_quote SET expires_at = ? WHERE id = ?",
                LocalDateTime.now(ZoneOffset.ofHours(8)).minusMinutes(1),
                expiredQuote.get("quoteId").asLong());
        quoteCache.evict(expiredQuote.get("quoteId").asLong());
        mockMvc.perform(post("/api/v1/users/me/orders")
                        .header("Authorization", bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderJson(
                                expiredQuote.get("quoteId").asLong(), productId, payment.get("id").asLong(),
                                "order-expired-quote-001", List.of(card("7000000012340002", "EXPIRED-TEST")))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40907));

        JsonNode mismatchQuote = createQuote(userToken, productId, 1);
        mockMvc.perform(post("/api/v1/users/me/orders")
                        .header("Authorization", bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderJson(
                                mismatchQuote.get("quoteId").asLong(), productId, payment.get("id").asLong(),
                                "order-mismatch-001",
                                List.of(card("7000000012340003", "MISMATCH-ONE"), card("7000000012340004", "MISMATCH-TWO")))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40914));
    }

    private String register(String mobile, String nickname) throws Exception {
        mockMvc.perform(post("/api/v1/auth/sms/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("mobile", mobile))))
                .andExpect(status().isOk());
        JsonNode registration = responseData(mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "mobile", mobile,
                                "smsCode", "246810",
                                "password", USER_PASSWORD,
                                "nickname", nickname))))
                .andExpect(status().isOk())
                .andReturn());
        return registration.get("accessToken").asText();
    }

    private String login(String mobile, String password) throws Exception {
        JsonNode login = responseData(mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("mobile", mobile, "password", password))))
                .andExpect(status().isOk())
                .andReturn());
        return login.get("accessToken").asText();
    }

    private JsonNode createQuote(String token, Long productId, int quantity) throws Exception {
        var request = post("/api/v1/quotes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of(
                        "cardProductId", productId,
                        "faceValue", new BigDecimal("100.00"),
                        "quantity", quantity)));
        if (token != null) {
            request.header("Authorization", bearer(token));
        }
        return responseData(mockMvc.perform(request)
                .andExpect(status().isOk())
                .andReturn());
    }

    private Map<String, Object> card(String cardNo, String cardPassword) {
        return Map.of(
                "cardNo", cardNo,
                "cardPassword", cardPassword,
                "faceValue", new BigDecimal("100.00"));
    }

    private String orderJson(
            long quoteId,
            long productId,
            long paymentAccountId,
            String idempotencyKey,
            List<Map<String, Object>> cards) throws Exception {
        return json(Map.of(
                "quoteId", quoteId,
                "cardProductId", productId,
                "cards", cards,
                "paymentAccountId", paymentAccountId,
                "sourceType", "EMPLOYEE_BENEFIT",
                "sourceDescription", "Integration test employee benefit",
                "idempotencyKey", idempotencyKey));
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
