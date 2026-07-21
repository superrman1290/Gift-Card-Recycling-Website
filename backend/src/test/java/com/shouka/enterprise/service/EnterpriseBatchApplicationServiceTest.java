package com.shouka.enterprise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.enterprise.dto.EnterpriseDtos.BatchCardRequest;
import com.shouka.enterprise.dto.EnterpriseDtos.BatchCreateRequest;
import com.shouka.enterprise.mapper.EnterpriseBatchItemMapper;
import com.shouka.enterprise.mapper.EnterpriseBatchMapper;
import com.shouka.enterprise.mapper.EnterpriseSettlementMapper;
import com.shouka.enterprise.model.EnterpriseBatchEntity;
import com.shouka.recoveryorder.mapper.RecoveryOrderCardMapper;
import com.shouka.recoveryorder.security.CardDataProtector;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EnterpriseBatchApplicationServiceTest {
    @Mock private EnterpriseBatchMapper batchMapper;
    @Mock private EnterpriseBatchItemMapper itemMapper;
    @Mock private EnterpriseSettlementMapper settlementMapper;
    @Mock private RecoveryOrderCardMapper recoveryCardMapper;
    @Mock private EnterpriseAccessService accessService;
    @Mock private EnterpriseBatchPricingService pricingService;
    @Mock private EnterpriseBatchFileParser fileParser;
    @Mock private CardDataProtector cardProtector;
    private EnterpriseBatchApplicationService service;

    @BeforeEach
    void setUp() {
        service = new EnterpriseBatchApplicationService(batchMapper, itemMapper, settlementMapper,
                recoveryCardMapper, accessService, pricingService, fileParser, cardProtector,
                Clock.fixed(Instant.parse("2026-07-20T07:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void returnsTheFirstBatchForAnIdenticalIdempotentReplay() {
        BatchCreateRequest request = request("BATCH-001", "idem-001");
        EnterpriseBatchEntity existing = existing("BATCH-001", "idem-001",
                requestHash(request));
        when(batchMapper.selectOne(any())).thenReturn(existing);
        when(itemMapper.selectList(any())).thenReturn(List.of());

        var response = service.create(7L, 9L, request, "JSON", null);

        assertThat(response.id()).isEqualTo(31L);
        assertThat(response.batchNo()).isEqualTo("BATCH-001");
    }

    @Test
    void rejectsReuseOfABatchNumberForDifferentCards() {
        BatchCreateRequest request = request("BATCH-001", "idem-001");
        EnterpriseBatchEntity existing = existing("BATCH-001", "idem-001", "different-hash");
        when(batchMapper.selectOne(any())).thenReturn(existing);

        assertThatThrownBy(() -> service.create(7L, 9L, request, "JSON", null))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getErrorCode())
                                .isEqualTo(ErrorCode.ENTERPRISE_BATCH_CONFLICT));
    }

    private BatchCreateRequest request(String batchNo, String idempotencyKey) {
        return new BatchCreateRequest(7L, batchNo, idempotencyKey, List.of(
                new BatchCardRequest("JD_ECARD", "6214000012345678", "ABCD-EFGH", new BigDecimal("100"))));
    }

    private EnterpriseBatchEntity existing(String batchNo, String idempotencyKey, String hash) {
        EnterpriseBatchEntity entity = new EnterpriseBatchEntity();
        entity.setId(31L);
        entity.setEnterpriseId(7L);
        entity.setBatchNo(batchNo);
        entity.setIdempotencyKey(idempotencyKey);
        entity.setRequestHash(hash);
        entity.setSourceType("JSON");
        entity.setStatus("SUCCEEDED");
        entity.setTotalCount(1);
        entity.setSuccessCount(1);
        entity.setFailedCount(0);
        entity.setTotalFaceValue(new BigDecimal("100.00"));
        entity.setEstimatedAmount(new BigDecimal("94.00"));
        return entity;
    }

    private String requestHash(BatchCreateRequest request) {
        String value = request.batchNo() + "|" + request.idempotencyKey()
                + "|JD_ECARD|6214000012345678|ABCD-EFGH|100";
        return com.shouka.common.util.Hashes.sha256(value);
    }
}
