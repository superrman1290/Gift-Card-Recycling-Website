package com.shouka.enterprise;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shouka.ShoukaApplication;
import com.shouka.auth.AuthTestConfiguration;
import com.shouka.enterprise.security.EnterpriseApiSignatureService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(classes = ShoukaApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({AuthTestConfiguration.class, EnterpriseTestConfiguration.class})
class EnterpriseOpenApiIntegrationTest {
    private static final String ADMIN_MOBILE = "13900000000";
    private static final String ADMIN_PASSWORD = "Admin@Test123";
    private static final String API_PATH = "/api/v1/open/enterprise/batches";
    private static final String SOURCE_IP = "203.0.113.80";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private EnterpriseApiSignatureService signatureService;

    @Test
    void enforcesEnterpriseIsolationBatchIdempotencyAndOpenApiSignatureControls() throws Exception {
        String adminToken = login(ADMIN_MOBILE, ADMIN_PASSWORD);
        EnterpriseAccount first = registerAndApprove(
                "13700137001", "91310000MA1K000001", "第一企业", adminToken);
        addIp(first.token(), SOURCE_IP);
        Credential credential = createCredential(first.token());

        String body = json(Map.of(
                "enterpriseId", first.enterpriseId(),
                "batchNo", "ENT-OPEN-001",
                "idempotencyKey", "ent-open-idem-001",
                "cards", List.of(
                        Map.of("cardProductCode", "JD_ECARD", "cardNo", "8800000012345671",
                                "cardPassword", "ENTERPRISE-NORMAL-001", "faceValue", 100),
                        Map.of("cardProductCode", "UNKNOWN_CARD", "cardNo", "8800000012345672",
                                "cardPassword", "ENTERPRISE-NORMAL-002", "faceValue", 100))));
        JsonNode firstResult = signedPost(
                credential, body, epochNow(), "nonce-open-001", SOURCE_IP);
        long batchId = firstResult.get("id").asLong();
        assertThat(firstResult.get("successCount").asInt()).isEqualTo(1);
        assertThat(firstResult.get("failedCount").asInt()).isEqualTo(1);
        assertThat(firstResult.get("items").get(1).get("failureReason").asText()).contains("卡种");

        signedPostExpecting(credential, body, epochNow(), "nonce-open-replay", SOURCE_IP,
                status().isOk(), null);
        assertThat(count("SELECT COUNT(*) FROM enterprise_batch WHERE enterprise_id = ?",
                first.enterpriseId())).isEqualTo(1);
        assertThat(count("SELECT COUNT(*) FROM enterprise_settlement WHERE batch_id = ?", batchId)).isEqualTo(1);

        signedPostExpecting(credential, body, epochNow(), "nonce-bad-signature", SOURCE_IP,
                status().isUnauthorized(), "bad-signature");
        signedPostExpecting(credential, body, String.valueOf(Instant.now().minusSeconds(600).getEpochSecond()),
                "nonce-stale", SOURCE_IP, status().isUnauthorized(), null);
        signedPostExpecting(credential, body, epochNow(), "nonce-reused", SOURCE_IP, status().isOk(), null);
        signedPostExpecting(credential, body, epochNow(), "nonce-reused", SOURCE_IP,
                status().isUnauthorized(), null);
        signedPostExpecting(credential, body, epochNow(), "nonce-wrong-ip", "198.51.100.44",
                status().isForbidden(), null);

        byte[] csv = ("cardProductCode,cardNo,cardPassword,faceValue\n"
                + "JD_ECARD,8800000012345681,ENTERPRISE-FILE-001,100.00\n")
                .getBytes(StandardCharsets.UTF_8);
        JsonNode fileBatch = importCsv(first.token(), "ENT-FILE-001", "file-idem-001", csv);
        JsonNode fileReplay = importCsv(first.token(), "ENT-FILE-002", "file-idem-002", csv);
        assertThat(fileReplay.get("id").asLong()).isEqualTo(fileBatch.get("id").asLong());

        EnterpriseAccount second = registerAndApprove(
                "13700137002", "91310000MA1K000002", "第二企业", adminToken);
        mockMvc.perform(get("/api/v1/enterprise/batches/{batchId}", batchId)
                        .header("Authorization", bearer(second.token())))
                .andExpect(status().isNotFound());

        assertThat(count("SELECT COUNT(*) FROM api_request_log", null)).isGreaterThanOrEqualTo(7);
        assertThat(count("SELECT COUNT(*) FROM enterprise_batch WHERE enterprise_id = ?",
                first.enterpriseId())).isEqualTo(2);
    }

    private EnterpriseAccount registerAndApprove(
            String mobile, String creditCode, String enterpriseName, String adminToken) throws Exception {
        mockMvc.perform(post("/api/v1/auth/sms/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("mobile", mobile))))
                .andExpect(status().isOk());
        JsonNode registered = data(mockMvc.perform(post("/api/v1/auth/enterprise/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "mobile", mobile, "smsCode", "246810", "password", "Enterprise@Test123",
                                "nickname", enterpriseName, "enterpriseName", enterpriseName,
                                "unifiedSocialCreditCode", creditCode, "contactName", "企业联系人"))))
                .andExpect(status().isOk()).andReturn());
        String token = registered.get("accessToken").asText();
        JsonNode profile = data(mockMvc.perform(get("/api/v1/enterprise/profile")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andReturn());
        long enterpriseId = profile.get("id").asLong();
        mockMvc.perform(post("/api/v1/admin/enterprises/{enterpriseId}/review", enterpriseId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("decision", "APPROVED"))))
                .andExpect(status().isOk());
        return new EnterpriseAccount(enterpriseId, token);
    }

    private void addIp(String token, String ip) throws Exception {
        mockMvc.perform(post("/api/v1/enterprise/ip-whitelist")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("ipAddress", ip, "remark", "integration"))))
                .andExpect(status().isOk());
    }

    private Credential createCredential(String token) throws Exception {
        JsonNode created = data(mockMvc.perform(post("/api/v1/enterprise/api-keys")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "integration"))))
                .andExpect(status().isOk()).andReturn());
        return new Credential(created.get("apiKey").get("appKey").asText(),
                created.get("apiSecret").asText());
    }

    private JsonNode signedPost(Credential credential, String body, String timestamp, String nonce,
            String ip) throws Exception {
        MvcResult result = signedPostExpecting(credential, body, timestamp, nonce, ip, status().isOk(), null);
        return data(result);
    }

    private MvcResult signedPostExpecting(Credential credential, String body, String timestamp,
            String nonce, String ip, org.springframework.test.web.servlet.ResultMatcher expectedStatus,
            String forcedSignature) throws Exception {
        String signature = forcedSignature == null
                ? signatureService.sign(credential.secret(), "POST", API_PATH, timestamp, nonce,
                        body.getBytes(StandardCharsets.UTF_8))
                : forcedSignature;
        return mockMvc.perform(post(API_PATH)
                        .with(request -> { request.setRemoteAddr(ip); return request; })
                        .header("X-App-Key", credential.appKey())
                        .header("X-Timestamp", timestamp)
                        .header("X-Nonce", nonce)
                        .header("X-Signature", signature)
                        .header("X-Idempotency-Key", "ent-open-idem-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(expectedStatus).andReturn();
    }

    private JsonNode importCsv(String token, String batchNo, String idempotencyKey, byte[] content)
            throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "cards.csv", "text/csv", content);
        return data(mockMvc.perform(multipart("/api/v1/enterprise/batches/import")
                        .file(file).param("batchNo", batchNo).param("idempotencyKey", idempotencyKey)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andReturn());
    }

    private String login(String mobile, String password) throws Exception {
        return data(mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("mobile", mobile, "password", password))))
                .andExpect(status().isOk()).andReturn()).get("accessToken").asText();
    }

    private JsonNode data(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsByteArray()).get("data");
    }

    private String json(Object value) throws Exception { return objectMapper.writeValueAsString(value); }
    private String bearer(String token) { return "Bearer " + token; }
    private String epochNow() { return String.valueOf(Instant.now().getEpochSecond()); }

    private long count(String sql, Long id) {
        Number value = id == null ? jdbcTemplate.queryForObject(sql, Number.class)
                : jdbcTemplate.queryForObject(sql, Number.class, id);
        return value == null ? 0 : value.longValue();
    }

    private record EnterpriseAccount(long enterpriseId, String token) { }
    private record Credential(String appKey, String secret) { }
}
