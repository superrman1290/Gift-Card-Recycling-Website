package com.shouka.recoveryorder.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.shouka.recoveryorder.mapper.RiskReviewMapper;
import com.shouka.recoveryorder.mapper.RiskRuleHitMapper;
import com.shouka.recoveryorder.model.RiskReviewEntity;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

@ExtendWith(MockitoExtension.class)
class RiskEvaluationServiceTest {
    @Mock private RiskReviewMapper reviewMapper;
    @Mock private RiskRuleHitMapper hitMapper;
    @Mock private RecoveryOrderStatusService statusService;
    @Mock private JdbcTemplate jdbcTemplate;

    @Test
    void resumesPersistedRiskDecisionWithoutEvaluatingRulesAgain() {
        RiskReviewEntity review = new RiskReviewEntity();
        review.setStatus("PENDING");
        when(reviewMapper.selectOne(any())).thenReturn(review);
        RiskEvaluationService service = service();

        assertThat(service.evaluate(17L).held()).isTrue();

        review.setStatus("AUTO_APPROVED");
        assertThat(service.evaluate(17L).held()).isFalse();
    }

    private RiskEvaluationService service() {
        return new RiskEvaluationService(
                reviewMapper, hitMapper, statusService, jdbcTemplate,
                7, new BigDecimal("1000"), new BigDecimal("5000"),
                new BigDecimal("20000"), 10, 5,
                Clock.fixed(Instant.parse("2026-07-21T12:00:00Z"), ZoneOffset.UTC));
    }
}
