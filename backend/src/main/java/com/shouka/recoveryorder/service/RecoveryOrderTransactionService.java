package com.shouka.recoveryorder.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shouka.cardcatalog.mapper.CardProductMapper;
import com.shouka.cardcatalog.model.CardProductEntity;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.common.util.RequestIds;
import com.shouka.quotation.mapper.CardQuoteMapper;
import com.shouka.quotation.model.CardQuoteEntity;
import com.shouka.quotation.service.QuoteApplicationService;
import com.shouka.recoveryorder.domain.OrderSourceType;
import com.shouka.recoveryorder.domain.OrderStatus;
import com.shouka.recoveryorder.domain.OrderStatusMachine;
import com.shouka.recoveryorder.dto.RecoveryOrderDtos.CardSubmissionRequest;
import com.shouka.recoveryorder.dto.RecoveryOrderDtos.CreateOrderRequest;
import com.shouka.recoveryorder.mapper.CardVerifyTaskMapper;
import com.shouka.recoveryorder.mapper.IdempotencyRecordMapper;
import com.shouka.recoveryorder.mapper.OrderStatusHistoryMapper;
import com.shouka.recoveryorder.mapper.RecoveryOrderCardMapper;
import com.shouka.recoveryorder.mapper.RecoveryOrderMapper;
import com.shouka.recoveryorder.model.CardVerifyTaskEntity;
import com.shouka.recoveryorder.model.IdempotencyRecordEntity;
import com.shouka.recoveryorder.model.OrderStatusHistoryEntity;
import com.shouka.recoveryorder.model.RecoveryOrderCardEntity;
import com.shouka.recoveryorder.model.RecoveryOrderEntity;
import com.shouka.recoveryorder.security.CardDataProtector;
import com.shouka.recoveryorder.security.RiskContextHasher;
import com.shouka.recoveryorder.service.RecoveryOrderApplicationService.OrderSubmissionContext;
import com.shouka.user.mapper.PaymentAccountMapper;
import com.shouka.user.model.PaymentAccountEntity;
import com.shouka.user.service.IdentityApplicationService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecoveryOrderTransactionService {

    private static final String IDEMPOTENCY_BUSINESS_TYPE = "USER_RECOVERY_ORDER";
    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);
    private static final DateTimeFormatter NUMBER_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final RecoveryOrderMapper orderMapper;
    private final RecoveryOrderCardMapper orderCardMapper;
    private final OrderStatusHistoryMapper historyMapper;
    private final IdempotencyRecordMapper idempotencyMapper;
    private final CardVerifyTaskMapper taskMapper;
    private final CardQuoteMapper quoteMapper;
    private final CardProductMapper productMapper;
    private final PaymentAccountMapper paymentAccountMapper;
    private final QuoteApplicationService quoteService;
    private final IdentityApplicationService identityService;
    private final CardDataProtector cardDataProtector;
    private final RiskContextHasher riskContextHasher;
    private final OrderRequestHasher requestHasher;
    private final OrderStatusMachine statusMachine;
    private final Clock clock;

    public RecoveryOrderTransactionService(
            RecoveryOrderMapper orderMapper,
            RecoveryOrderCardMapper orderCardMapper,
            OrderStatusHistoryMapper historyMapper,
            IdempotencyRecordMapper idempotencyMapper,
            CardVerifyTaskMapper taskMapper,
            CardQuoteMapper quoteMapper,
            CardProductMapper productMapper,
            PaymentAccountMapper paymentAccountMapper,
            QuoteApplicationService quoteService,
            IdentityApplicationService identityService,
            CardDataProtector cardDataProtector,
            RiskContextHasher riskContextHasher,
            OrderRequestHasher requestHasher,
            OrderStatusMachine statusMachine,
            Clock clock) {
        this.orderMapper = orderMapper;
        this.orderCardMapper = orderCardMapper;
        this.historyMapper = historyMapper;
        this.idempotencyMapper = idempotencyMapper;
        this.taskMapper = taskMapper;
        this.quoteMapper = quoteMapper;
        this.productMapper = productMapper;
        this.paymentAccountMapper = paymentAccountMapper;
        this.quoteService = quoteService;
        this.identityService = identityService;
        this.cardDataProtector = cardDataProtector;
        this.riskContextHasher = riskContextHasher;
        this.requestHasher = requestHasher;
        this.statusMachine = statusMachine;
        this.clock = clock;
    }

    /** Atomically persists an order, encrypted cards, initial history, tasks and idempotency result. */
    @Transactional
    public CreationOutcome create(
            Long userId, CreateOrderRequest request, OrderSubmissionContext context) {
        String requestHash = requestHasher.hash(request);
        IdempotencyRecordEntity existing = findIdempotency(request.idempotencyKey());
        if (existing != null) {
            return resolveExisting(userId, requestHash, existing);
        }

        identityService.requireApproved(userId);
        PaymentAccountEntity paymentAccount = requireOwnedPaymentAccount(userId, request.paymentAccountId());
        RecoveryOrderEntity quoteOrder = findByQuoteId(request.quoteId());
        if (quoteOrder != null) {
            throw new BusinessException(ErrorCode.QUOTE_ALREADY_USED);
        }
        CardQuoteEntity quote = quoteService.requireUsable(request.quoteId());
        validateQuoteOwnership(userId, quote);
        validateRequestMatchesQuote(request, quote);
        CardProductEntity product = productMapper.selectById(quote.getProductId());
        if (product == null) {
            throw new BusinessException(ErrorCode.CARD_PRODUCT_NOT_FOUND);
        }
        OrderSourceType.valueOf(request.sourceType());
        List<PreparedCard> preparedCards = prepareCards(request.cards());
        ensureCardsAreNew(preparedCards);

        LocalDateTime now = now();
        IdempotencyRecordEntity idempotency = new IdempotencyRecordEntity();
        idempotency.setBusinessType(IDEMPOTENCY_BUSINESS_TYPE);
        idempotency.setIdempotencyKey(request.idempotencyKey());
        idempotency.setOwnerId(userId);
        idempotency.setRequestHash(requestHash);
        idempotency.setStatus("PROCESSING");
        idempotency.setExpiresAt(now.plusDays(1));
        idempotency.setUpdatedAt(now);
        idempotencyMapper.insert(idempotency);

        statusMachine.requireInitial(OrderStatus.SUBMITTED);
        RecoveryOrderEntity order = new RecoveryOrderEntity();
        order.setOrderNo(newBusinessNo("RO", now));
        order.setUserId(userId);
        order.setQuoteId(quote.getId());
        order.setProductId(quote.getProductId());
        order.setDenominationId(quote.getDenominationId());
        order.setPaymentAccountId(paymentAccount.getId());
        order.setFaceValue(quote.getFaceValue());
        order.setQuantity(quote.getQuantity());
        order.setTotalFaceValue(quote.getFaceValue()
                .multiply(BigDecimal.valueOf(quote.getQuantity()))
                .setScale(2, RoundingMode.UNNECESSARY));
        order.setRecoveryRate(quote.getRecoveryRate());
        order.setEstimatedAmount(quote.getEstimatedAmount());
        order.setSourceType(request.sourceType());
        order.setSourceDescription(trimToNull(request.sourceDescription()));
        order.setSubmissionIpHash(riskContextHasher.hashIpAddress(context.ipAddress()));
        order.setDeviceFingerprintHash(
                riskContextHasher.hashDeviceFingerprint(context.deviceFingerprint()));
        order.setStatus(OrderStatus.SUBMITTED.name());
        order.setSubmittedAt(now);
        order.setUpdatedAt(now);
        try {
            orderMapper.insert(order);
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(ErrorCode.QUOTE_ALREADY_USED);
        }

        for (PreparedCard prepared : preparedCards) {
            RecoveryOrderCardEntity card = new RecoveryOrderCardEntity();
            card.setOrderId(order.getId());
            card.setProductId(order.getProductId());
            card.setCardNoEncrypted(cardDataProtector.encryptCardNo(prepared.cardNo()));
            card.setCardPasswordEncrypted(cardDataProtector.encryptCardPassword(prepared.cardPassword()));
            card.setCardNoHash(prepared.cardNoHash());
            card.setCardNoMasked(cardDataProtector.maskCardNo(prepared.cardNo()));
            card.setFaceValue(prepared.faceValue());
            card.setStatus("PENDING");
            card.setUpdatedAt(now);
            try {
                orderCardMapper.insert(card);
            } catch (DuplicateKeyException exception) {
                throw new BusinessException(ErrorCode.DUPLICATE_CARD_SUBMISSION);
            }
            insertTask(order.getId(), card.getId(), now);
        }

        insertInitialHistory(order, userId, now);
        quote.setStatus("CONSUMED");
        quote.setUpdatedAt(now);
        quoteMapper.updateById(quote);

        idempotency.setResourceType("RECOVERY_ORDER");
        idempotency.setResourceId(order.getId());
        idempotency.setStatus("COMPLETED");
        idempotency.setUpdatedAt(now);
        idempotencyMapper.updateById(idempotency);
        return new CreationOutcome(order.getId(), true);
    }

    /** Resolves the winner after a concurrent request inserted the same idempotency key first. */
    @Transactional(readOnly = true)
    public CreationOutcome resolveAfterConflict(Long userId, CreateOrderRequest request) {
        IdempotencyRecordEntity existing = findIdempotency(request.idempotencyKey());
        if (existing == null) {
            throw new BusinessException(ErrorCode.IDEMPOTENCY_CONFLICT);
        }
        return resolveExisting(userId, requestHasher.hash(request), existing);
    }

    private CreationOutcome resolveExisting(
            Long userId, String requestHash, IdempotencyRecordEntity existing) {
        if (!userId.equals(existing.getOwnerId()) || !requestHash.equals(existing.getRequestHash())) {
            throw new BusinessException(ErrorCode.IDEMPOTENCY_CONFLICT);
        }
        if (!"COMPLETED".equals(existing.getStatus()) || existing.getResourceId() == null) {
            throw new BusinessException(ErrorCode.IDEMPOTENCY_CONFLICT, "相同请求正在处理中，请稍后重试");
        }
        return new CreationOutcome(existing.getResourceId(), false);
    }

    private List<PreparedCard> prepareCards(List<CardSubmissionRequest> cards) {
        return cards.stream().map(card -> {
            String cardNo = cardDataProtector.normalizeCardNo(card.cardNo());
            String password = cardDataProtector.normalizeCardPassword(card.cardPassword());
            if (cardNo.length() < 6 || password.length() < 4) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "卡号或卡密格式不正确");
            }
            return new PreparedCard(
                    cardNo,
                    password,
                    cardDataProtector.hashCardNo(cardNo),
                    card.faceValue().setScale(2, RoundingMode.UNNECESSARY));
        }).toList();
    }

    private void ensureCardsAreNew(List<PreparedCard> cards) {
        Set<String> hashes = new HashSet<>();
        for (PreparedCard card : cards) {
            if (!hashes.add(card.cardNoHash())) {
                throw new BusinessException(ErrorCode.DUPLICATE_CARD_SUBMISSION);
            }
        }
        long existing = orderCardMapper.selectCount(new LambdaQueryWrapper<RecoveryOrderCardEntity>()
                .in(RecoveryOrderCardEntity::getCardNoHash, hashes));
        if (existing > 0) {
            throw new BusinessException(ErrorCode.DUPLICATE_CARD_SUBMISSION);
        }
    }

    private void validateQuoteOwnership(Long userId, CardQuoteEntity quote) {
        if (quote.getUserId() != null && !userId.equals(quote.getUserId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
    }

    private void validateRequestMatchesQuote(CreateOrderRequest request, CardQuoteEntity quote) {
        if (!request.cardProductId().equals(quote.getProductId())
                || request.cards().size() != quote.getQuantity()
                || request.cards().stream().anyMatch(card -> card.faceValue()
                        .setScale(2, RoundingMode.UNNECESSARY)
                        .compareTo(quote.getFaceValue()) != 0)) {
            throw new BusinessException(ErrorCode.ORDER_REQUEST_MISMATCH);
        }
    }

    private PaymentAccountEntity requireOwnedPaymentAccount(Long userId, Long paymentAccountId) {
        PaymentAccountEntity account = paymentAccountMapper.selectOne(
                new LambdaQueryWrapper<PaymentAccountEntity>()
                        .eq(PaymentAccountEntity::getId, paymentAccountId)
                        .eq(PaymentAccountEntity::getUserId, userId));
        if (account == null) {
            throw new BusinessException(ErrorCode.PAYMENT_ACCOUNT_NOT_FOUND);
        }
        return account;
    }

    private RecoveryOrderEntity findByQuoteId(Long quoteId) {
        return orderMapper.selectOne(new LambdaQueryWrapper<RecoveryOrderEntity>()
                .eq(RecoveryOrderEntity::getQuoteId, quoteId));
    }

    private IdempotencyRecordEntity findIdempotency(String idempotencyKey) {
        return idempotencyMapper.selectOne(new LambdaQueryWrapper<IdempotencyRecordEntity>()
                .eq(IdempotencyRecordEntity::getBusinessType, IDEMPOTENCY_BUSINESS_TYPE)
                .eq(IdempotencyRecordEntity::getIdempotencyKey, idempotencyKey));
    }

    private void insertInitialHistory(RecoveryOrderEntity order, Long userId, LocalDateTime now) {
        OrderStatusHistoryEntity history = new OrderStatusHistoryEntity();
        history.setOrderId(order.getId());
        history.setOldStatus(null);
        history.setNewStatus(order.getStatus());
        history.setOperationType("ORDER_SUBMITTED");
        history.setOperatorType("USER");
        history.setOperatorId(userId);
        history.setRemark("用户提交卡券回收订单");
        history.setRequestId(RequestIds.current());
        history.setCreatedAt(now);
        historyMapper.insert(history);
    }

    private void insertTask(Long orderId, Long orderCardId, LocalDateTime now) {
        CardVerifyTaskEntity task = new CardVerifyTaskEntity();
        task.setTaskNo(newBusinessNo("VT", now));
        task.setMessageId(UUID.randomUUID().toString());
        task.setOrderId(orderId);
        task.setOrderCardId(orderCardId);
        task.setStatus("PENDING");
        task.setPublishAttempts(0);
        task.setUpdatedAt(now);
        taskMapper.insert(task);
    }

    private String newBusinessNo(String prefix, LocalDateTime now) {
        return prefix + NUMBER_TIME_FORMAT.format(now)
                + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT);
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), BUSINESS_ZONE_OFFSET);
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public record CreationOutcome(Long orderId, boolean created) {
    }

    private record PreparedCard(
            String cardNo,
            String cardPassword,
            String cardNoHash,
            BigDecimal faceValue) {
    }
}
