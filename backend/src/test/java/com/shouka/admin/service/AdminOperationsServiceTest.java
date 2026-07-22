package com.shouka.admin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.shouka.admin.dto.AdminOperationsDtos.ProductRankingResponse;
import com.shouka.admin.dto.AdminOperationsDtos.StatisticsResponse;
import com.shouka.common.encryption.SensitiveDataCipher;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

class AdminOperationsServiceTest {

    @Test
    @SuppressWarnings("unchecked")
    void calculatesStatisticsFromDatabaseAggregates() {
        JdbcTemplate jdbc = org.mockito.Mockito.mock(JdbcTemplate.class);
        when(jdbc.queryForObject(anyString(), org.mockito.ArgumentMatchers.eq(Long.class)))
                .thenReturn(100L, 70L, 8L, 50L, 20L, 15L, 4L, 30L);
        when(jdbc.queryForObject(anyString(), org.mockito.ArgumentMatchers.eq(BigDecimal.class)))
                .thenReturn(new BigDecimal("8500.00"), new BigDecimal("6000.00"),
                        new BigDecimal("2000.00"), new BigDecimal("1600.00"));
        when(jdbc.query(anyString(), any(RowMapper.class))).thenReturn(List.of(
                new ProductRankingResponse(1L, "STEAM", "Steam", 20L, new BigDecimal("3800.00"))));

        StatisticsResponse result = new AdminOperationsService(jdbc, org.mockito.Mockito.mock(SensitiveDataCipher.class), Clock.systemUTC())
                .statistics();

        assertThat(result.registeredUsers()).isEqualTo(100);
        assertThat(result.verifiedUsers()).isEqualTo(70);
        assertThat(result.verificationSuccessRate()).isEqualByComparingTo("75.00");
        assertThat(result.verificationFailureRate()).isEqualByComparingTo("25.00");
        assertThat(result.estimatedMargin()).isEqualByComparingTo("400.00");
        assertThat(result.productRanking()).hasSize(1);
    }
}
