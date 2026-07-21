package com.shouka.quotation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shouka.ShoukaApplication;
import com.shouka.auth.AuthTestConfiguration;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.quotation.service.QuoteApplicationService;
import com.shouka.quotation.service.QuoteCache;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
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
@Import({AuthTestConfiguration.class, QuotationTestConfiguration.class})
class CardQuotationIntegrationTest {

    private static final String ADMIN_MOBILE = "13900000000";
    private static final String ADMIN_PASSWORD = "Admin@Test123";
    private static final String USER_MOBILE = "13600136000";
    private static final String USER_PASSWORD = "User@Test123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private QuoteCache quoteCache;

    @Autowired
    private QuoteApplicationService quoteService;

    @Test
    void completesPublicQuotationAndAdministrativeCatalogWorkflow() throws Exception {
        mockMvc.perform(get("/api/v1/cards/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.code == 'ECOMMERCE')]").exists());

        Long jdProductId = jdbcTemplate.queryForObject(
                "SELECT id FROM card_product WHERE code = 'JD_ECARD'", Long.class);
        mockMvc.perform(get("/api/v1/cards/products/{productId}", jdProductId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value("JD_ECARD"))
                .andExpect(jsonPath("$.data.denominations[0].recoveryRate").isNumber());

        JsonNode quote = responseData(mockMvc.perform(post("/api/v1/quotes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "cardProductId", jdProductId,
                                "faceValue", new BigDecimal("100.00"),
                                "quantity", 3))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.estimatedAmount").value(282.00))
                .andExpect(jsonPath("$.data.recoveryRate").value(0.940000))
                .andExpect(jsonPath("$.data.valid").value(true))
                .andReturn());
        Long quoteId = quote.get("quoteId").asLong();
        assertThat(quoteCache.get(quoteId)).isPresent();

        mockMvc.perform(get("/api/v1/admin/card-catalog/categories"))
                .andExpect(status().isUnauthorized());

        String userToken = registerUser();
        mockMvc.perform(get("/api/v1/admin/card-catalog/categories")
                        .header("Authorization", bearer(userToken)))
                .andExpect(status().isForbidden());

        String adminToken = login(ADMIN_MOBILE, ADMIN_PASSWORD);
        JsonNode category = responseData(mockMvc.perform(post("/api/v1/admin/card-catalog/categories")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "code", "TEST_SERVICES",
                                "name", "Test services",
                                "description", "Integration test category",
                                "sortOrder", 90,
                                "enabled", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enabled").value(true))
                .andReturn());
        Long categoryId = category.get("id").asLong();

        Map<String, Object> productRequest = new LinkedHashMap<>();
        productRequest.put("categoryId", categoryId);
        productRequest.put("code", "TEST_GIFT_CARD");
        productRequest.put("name", "Test gift card");
        productRequest.put("issuer", "Test issuer");
        productRequest.put("description", "Integration test product");
        productRequest.put("imageUrl", "/images/cards/test.webp");
        productRequest.put("redemptionInstructions", "Use for integration testing");
        productRequest.put("sortOrder", 10);
        productRequest.put("enabled", true);
        JsonNode product = responseData(mockMvc.perform(post("/api/v1/admin/card-catalog/products")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(productRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value("TEST_GIFT_CARD"))
                .andReturn());
        Long productId = product.get("id").asLong();

        productRequest.put("name", "Updated test gift card");
        mockMvc.perform(put("/api/v1/admin/card-catalog/products/{productId}", productId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(productRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Updated test gift card"));

        JsonNode denomination = responseData(mockMvc.perform(post(
                                "/api/v1/admin/card-catalog/products/{productId}/denominations", productId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "faceValue", new BigDecimal("888.00"),
                                "sortOrder", 10,
                                "enabled", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.faceValue").value(888.00))
                .andReturn());
        Long denominationId = denomination.get("id").asLong();

        upsertRate(adminToken, denominationId, "0.810000", "Initial test rate");
        upsertRate(adminToken, denominationId, "0.820000", "Adjusted test rate");
        mockMvc.perform(get("/api/v1/admin/recovery-rates/history")
                        .param("productId", productId.toString())
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].oldRate").value(0.810000))
                .andExpect(jsonPath("$.data[0].newRate").value(0.820000))
                .andExpect(jsonPath("$.data[0].changeReason").value("Adjusted test rate"));

        mockMvc.perform(patch("/api/v1/admin/card-catalog/products/{productId}/status", productId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enabled").value(false));
        mockMvc.perform(get("/api/v1/cards/products/{productId}", productId))
                .andExpect(status().isNotFound());

        setProductEnabled(adminToken, productId, true);
        mockMvc.perform(patch("/api/v1/admin/card-catalog/categories/{categoryId}/status", categoryId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enabled").value(false));
        mockMvc.perform(get("/api/v1/cards/products/{productId}", productId))
                .andExpect(status().isNotFound());

        jdbcTemplate.update(
                "UPDATE card_quote SET expires_at = ? WHERE id = ?",
                LocalDateTime.now(ZoneOffset.ofHours(8)).minusMinutes(1),
                quoteId);
        quoteCache.evict(quoteId);
        mockMvc.perform(get("/api/v1/quotes/{quoteId}", quoteId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.valid").value(false));
        assertThatThrownBy(() -> quoteService.requireUsable(quoteId))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.QUOTE_EXPIRED));
    }

    private String registerUser() throws Exception {
        mockMvc.perform(post("/api/v1/auth/sms/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("mobile", USER_MOBILE))))
                .andExpect(status().isOk());
        JsonNode registration = responseData(mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "mobile", USER_MOBILE,
                                "smsCode", "246810",
                                "password", USER_PASSWORD,
                                "nickname", "catalog-user"))))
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

    private void upsertRate(String token, Long denominationId, String rate, String reason) throws Exception {
        mockMvc.perform(put("/api/v1/admin/recovery-rates/{denominationId}", denominationId)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "recoveryRate", new BigDecimal(rate),
                                "enabled", true,
                                "changeReason", reason))))
                .andExpect(status().isOk());
    }

    private void setProductEnabled(String token, Long productId, boolean enabled) throws Exception {
        mockMvc.perform(patch("/api/v1/admin/card-catalog/products/{productId}/status", productId)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("enabled", enabled))))
                .andExpect(status().isOk());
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
