package com.shouka.recoveryorder.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shouka.recoveryorder.domain.OrderStatus;
import com.shouka.recoveryorder.domain.RiskLevel;
import com.shouka.recoveryorder.domain.RiskReviewStatus;
import com.shouka.recoveryorder.mapper.RiskReviewMapper;
import com.shouka.recoveryorder.mapper.RiskRuleHitMapper;
import com.shouka.recoveryorder.model.RecoveryOrderEntity;
import com.shouka.recoveryorder.model.RiskReviewEntity;
import com.shouka.recoveryorder.model.RiskRuleHitEntity;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RiskEvaluationService {
    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);

    private final RiskReviewMapper reviewMapper;
    private final RiskRuleHitMapper hitMapper;
    private final RecoveryOrderStatusService statusService;
    private final JdbcTemplate jdbcTemplate;
    private final int newUserDays;
    private final BigDecimal newUserLargeAmount;
    private final BigDecimal dailyLimit;
    private final BigDecimal monthlyLimit;
    private final int frequencyWindowMinutes;
    private final int frequencyLimit;
    private final Clock clock;

    public RiskEvaluationService(
            RiskReviewMapper reviewMapper,
            RiskRuleHitMapper hitMapper,
            RecoveryOrderStatusService statusService,
            JdbcTemplate jdbcTemplate,
            @Value("${app.risk.new-user-days:7}") int newUserDays,
            @Value("${app.risk.new-user-large-amount:1000}") BigDecimal newUserLargeAmount,
            @Value("${app.risk.daily-limit:5000}") BigDecimal dailyLimit,
            @Value("${app.risk.monthly-limit:20000}") BigDecimal monthlyLimit,
            @Value("${app.risk.frequency-window-minutes:10}") int frequencyWindowMinutes,
            @Value("${app.risk.frequency-limit:5}") int frequencyLimit,
            Clock clock) {
        this.reviewMapper = reviewMapper;
        this.hitMapper = hitMapper;
        this.statusService = statusService;
        this.jdbcTemplate = jdbcTemplate;
        this.newUserDays = newUserDays;
        this.newUserLargeAmount = newUserLargeAmount;
        this.dailyLimit = dailyLimit;
        this.monthlyLimit = monthlyLimit;
        this.frequencyWindowMinutes = frequencyWindowMinutes;
        this.frequencyLimit = frequencyLimit;
        this.clock = clock;
    }

    @Transactional
    public RiskOutcome evaluate(Long orderId) {
        RiskReviewEntity existing = reviewMapper.selectOne(new LambdaQueryWrapper<RiskReviewEntity>()
                .eq(RiskReviewEntity::getOrderId, orderId));
        if (existing != null) {
            return resume(existing);
        }

        RecoveryOrderEntity order = statusService.find(orderId);
        List<RiskHit> hits = evaluateRules(order);
        RiskLevel level = hits.stream()
                .map(RiskHit::level)
                .max(Comparator.comparingInt(this::rank))
                .orElse(RiskLevel.LOW);
        int score = Math.min(100, hits.stream().mapToInt(RiskHit::score).sum());
        LocalDateTime now = now();

        RiskReviewEntity review = new RiskReviewEntity();
        review.setOrderId(orderId);
        review.setRiskLevel(level.name());
        review.setScore(score);
        review.setStatus(hits.isEmpty()
                ? RiskReviewStatus.AUTO_APPROVED.name()
                : RiskReviewStatus.PENDING.name());
        review.setDecision(hits.isEmpty() ? "APPROVED" : null);
        review.setRemark(hits.isEmpty() ? "基础风控自动通过" : "命中基础风控规则，等待人工审核");
        review.setReviewedAt(hits.isEmpty() ? now : null);
        review.setCreatedAt(now);
        review.setUpdatedAt(now);
        reviewMapper.insert(review);

        for (RiskHit hit : hits) {
            RiskRuleHitEntity entity = new RiskRuleHitEntity();
            entity.setRiskReviewId(review.getId());
            entity.setOrderId(orderId);
            entity.setRuleCode(hit.ruleCode());
            entity.setRiskLevel(hit.level().name());
            entity.setEvidence(hit.evidence());
            entity.setCreatedAt(now);
            hitMapper.insert(entity);
        }

        if (OrderStatus.SUBMITTED.name().equals(order.getStatus())) {
            statusService.transition(orderId, OrderStatus.RISK_REVIEWING,
                    "SYSTEM", null, "RISK_EVALUATION_STARTED", "开始基础风控评估");
        }
        if (hits.isEmpty()) {
            statusService.transition(orderId, OrderStatus.VERIFYING,
                    "SYSTEM", null, "RISK_AUTO_APPROVED", "基础风控自动通过");
            return new RiskOutcome(review, false);
        }
        return new RiskOutcome(review, true);
    }

    private RiskOutcome resume(RiskReviewEntity review) {
        boolean held = RiskReviewStatus.PENDING.name().equals(review.getStatus())
                || RiskReviewStatus.FROZEN.name().equals(review.getStatus())
                || RiskReviewStatus.REJECTED.name().equals(review.getStatus());
        return new RiskOutcome(review, held);
    }

    private List<RiskHit> evaluateRules(RecoveryOrderEntity order) {
        List<RiskHit> hits = new ArrayList<>();
        LocalDateTime now = now();
        LocalDateTime userCreatedAt = jdbcTemplate.queryForObject(
                "SELECT created_at FROM sys_user WHERE id = ?", LocalDateTime.class, order.getUserId());
        if (userCreatedAt != null
                && userCreatedAt.isAfter(now.minusDays(newUserDays))
                && order.getEstimatedAmount().compareTo(newUserLargeAmount) >= 0) {
            hits.add(new RiskHit("NEW_USER_LARGE_ORDER", RiskLevel.HIGH, 55,
                    "注册未满 " + newUserDays + " 天且订单金额达到新用户阈值"));
        }

        BigDecimal dailyAmount = amountSince(order.getUserId(), now.toLocalDate().atStartOfDay());
        if (dailyAmount.compareTo(dailyLimit) > 0) {
            hits.add(new RiskHit("DAILY_AMOUNT_LIMIT", RiskLevel.HIGH, 70,
                    "当日累计金额超过配置阈值"));
        }
        BigDecimal monthlyAmount = amountSince(order.getUserId(), now.withDayOfMonth(1).toLocalDate().atStartOfDay());
        if (monthlyAmount.compareTo(monthlyLimit) > 0) {
            hits.add(new RiskHit("MONTHLY_AMOUNT_LIMIT", RiskLevel.CRITICAL, 90,
                    "当月累计金额超过配置阈值"));
        }

        Long recentOrders = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM recovery_order WHERE user_id = ? AND submitted_at >= ? AND deleted = 0",
                Long.class, order.getUserId(), now.minusMinutes(frequencyWindowMinutes));
        if (recentOrders != null && recentOrders >= frequencyLimit) {
            hits.add(new RiskHit("ABNORMAL_SUBMISSION_FREQUENCY", RiskLevel.MEDIUM, 40,
                    "短时间订单数量达到 " + recentOrders));
        }

        Long accountUsers = jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT user_id) FROM recovery_order WHERE payment_account_id = ? AND deleted = 0",
                Long.class, order.getPaymentAccountId());
        if (accountUsers != null && accountUsers > 1) {
            hits.add(new RiskHit("SHARED_PAYMENT_ACCOUNT", RiskLevel.HIGH, 75,
                    "同一收款账户关联多个用户订单"));
        }

        addContextRule(hits, order, order.getDeviceFingerprintHash(),
                "device_fingerprint_hash", "SAME_DEVICE_MULTIPLE_ACCOUNTS",
                RiskLevel.HIGH, 75, "同一设备关联多个用户订单");
        addContextRule(hits, order, order.getSubmissionIpHash(),
                "submission_ip_hash", "SAME_IP_MULTIPLE_ACCOUNTS",
                RiskLevel.MEDIUM, 45, "同一提交 IP 关联多个用户订单");

        Long matchingIdentityAndAccount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_identity_verification identity_record "
                        + "JOIN user_payment_account payment_account "
                        + "ON payment_account.user_id = identity_record.user_id "
                        + "WHERE identity_record.user_id = ? AND payment_account.id = ? "
                        + "AND identity_record.status = 'APPROVED' AND payment_account.deleted = 0 "
                        + "AND identity_record.real_name = payment_account.account_name",
                Long.class, order.getUserId(), order.getPaymentAccountId());
        if (matchingIdentityAndAccount == null || matchingIdentityAndAccount == 0) {
            hits.add(new RiskHit("IDENTITY_PAYMENT_ACCOUNT_MISMATCH", RiskLevel.CRITICAL, 95,
                    "实名信息与收款账户姓名不一致"));
        }

        Long duplicateCards = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM recovery_order_card current_card "
                        + "JOIN recovery_order_card other_card "
                        + "ON other_card.card_no_hash = current_card.card_no_hash "
                        + "AND other_card.id <> current_card.id "
                        + "WHERE current_card.order_id = ? "
                        + "AND current_card.deleted = 0 AND other_card.deleted = 0",
                Long.class, order.getId());
        if (duplicateCards != null && duplicateCards > 0) {
            hits.add(new RiskHit("DUPLICATE_CARD_NUMBER", RiskLevel.CRITICAL, 100,
                    "订单卡号与历史卡券重复"));
        }

        String productCode = jdbcTemplate.queryForObject(
                "SELECT code FROM card_product WHERE id = ?", String.class, order.getProductId());
        if (productCode != null && productCode.toUpperCase().contains("HIGH_RISK")) {
            hits.add(new RiskHit("HIGH_RISK_CARD_PRODUCT", RiskLevel.HIGH, 65,
                    "卡种被标记为高风险卡种"));
        }

        Long verificationErrors = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM card_verify_record record "
                        + "JOIN recovery_order related ON related.id = record.order_id "
                        + "WHERE related.user_id = ? AND record.result_code IN "
                        + "('INVALID_CARD','USED','INSUFFICIENT_BALANCE')",
                Long.class, order.getUserId());
        if (verificationErrors != null && verificationErrors >= 3) {
            hits.add(new RiskHit("CONSECUTIVE_VERIFICATION_ERRORS", RiskLevel.HIGH, 80,
                    "历史验卡失败次数达到 " + verificationErrors));
        }
        return hits;
    }

    private void addContextRule(
            List<RiskHit> hits,
            RecoveryOrderEntity order,
            String contextHash,
            String column,
            String ruleCode,
            RiskLevel level,
            int score,
            String evidence) {
        if (contextHash == null) {
            return;
        }
        Long users = jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT user_id) FROM recovery_order WHERE " + column
                        + " = ? AND deleted = 0",
                Long.class, contextHash);
        if (users != null && users > 1) {
            hits.add(new RiskHit(ruleCode, level, score, evidence));
        }
    }

    private BigDecimal amountSince(Long userId, LocalDateTime from) {
        BigDecimal value = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(estimated_amount), 0) FROM recovery_order "
                        + "WHERE user_id = ? AND submitted_at >= ? AND deleted = 0",
                BigDecimal.class, userId, from);
        return value == null ? BigDecimal.ZERO : value;
    }

    private int rank(RiskLevel level) {
        return switch (level) {
            case LOW -> 0;
            case MEDIUM -> 1;
            case HIGH -> 2;
            case CRITICAL -> 3;
        };
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), BUSINESS_ZONE_OFFSET);
    }

    public record RiskOutcome(RiskReviewEntity review, boolean held) { }

    private record RiskHit(String ruleCode, RiskLevel level, int score, String evidence) { }
}
