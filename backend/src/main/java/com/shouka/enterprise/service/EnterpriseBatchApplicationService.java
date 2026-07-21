package com.shouka.enterprise.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.common.response.PageResponse;
import com.shouka.common.util.Hashes;
import com.shouka.enterprise.dto.EnterpriseDtos.BatchCardRequest;
import com.shouka.enterprise.dto.EnterpriseDtos.BatchCreateRequest;
import com.shouka.enterprise.dto.EnterpriseDtos.BatchItemResponse;
import com.shouka.enterprise.dto.EnterpriseDtos.BatchResponse;
import com.shouka.enterprise.mapper.EnterpriseBatchItemMapper;
import com.shouka.enterprise.mapper.EnterpriseBatchMapper;
import com.shouka.enterprise.mapper.EnterpriseSettlementMapper;
import com.shouka.enterprise.model.EnterpriseBatchEntity;
import com.shouka.enterprise.model.EnterpriseBatchItemEntity;
import com.shouka.enterprise.model.EnterpriseSettlementEntity;
import com.shouka.recoveryorder.mapper.RecoveryOrderCardMapper;
import com.shouka.recoveryorder.model.RecoveryOrderCardEntity;
import com.shouka.recoveryorder.security.CardDataProtector;
import java.io.IOException;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EnterpriseBatchApplicationService {
    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);
    private static final DateTimeFormatter NO_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private final EnterpriseBatchMapper batchMapper;
    private final EnterpriseBatchItemMapper itemMapper;
    private final EnterpriseSettlementMapper settlementMapper;
    private final RecoveryOrderCardMapper recoveryCardMapper;
    private final EnterpriseAccessService accessService;
    private final EnterpriseBatchPricingService pricingService;
    private final EnterpriseBatchFileParser fileParser;
    private final CardDataProtector cardProtector;
    private final Clock clock;

    public EnterpriseBatchApplicationService(
            EnterpriseBatchMapper batchMapper, EnterpriseBatchItemMapper itemMapper,
            EnterpriseSettlementMapper settlementMapper, RecoveryOrderCardMapper recoveryCardMapper,
            EnterpriseAccessService accessService, EnterpriseBatchPricingService pricingService,
            EnterpriseBatchFileParser fileParser, CardDataProtector cardProtector, Clock clock) {
        this.batchMapper = batchMapper;
        this.itemMapper = itemMapper;
        this.settlementMapper = settlementMapper;
        this.recoveryCardMapper = recoveryCardMapper;
        this.accessService = accessService;
        this.pricingService = pricingService;
        this.fileParser = fileParser;
        this.cardProtector = cardProtector;
        this.clock = clock;
    }

    public BatchResponse createForUser(Long userId, BatchCreateRequest request) {
        EnterpriseAccessService.EnterpriseContext context = accessService.requireApprovedMember(userId);
        validateEnterpriseId(request.enterpriseId(), context.enterprise().getId());
        return create(context.enterprise().getId(), userId, request, "JSON", null);
    }

    public BatchResponse createForApi(Long enterpriseId, BatchCreateRequest request) {
        accessService.requireApproved(enterpriseId);
        validateEnterpriseId(request.enterpriseId(), enterpriseId);
        return create(enterpriseId, null, request, "API", null);
    }

    public BatchResponse importFile(Long userId, String batchNo, String idempotencyKey,
            String filename, byte[] content) {
        EnterpriseAccessService.EnterpriseContext context = accessService.requireApprovedMember(userId);
        List<BatchCardRequest> cards = fileParser.parse(filename, content);
        String source = filename != null && filename.toLowerCase(Locale.ROOT).endsWith(".csv") ? "CSV" : "EXCEL";
        BatchCreateRequest request = new BatchCreateRequest(
                context.enterprise().getId(), batchNo, idempotencyKey, cards);
        return create(context.enterprise().getId(), userId, request, source, sha256(content));
    }

    @Transactional
    public BatchResponse create(Long enterpriseId, Long createdBy, BatchCreateRequest request,
            String sourceType, String fileHash) {
        if (request.cards().size() > 1000) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "单个批次最多 1000 张卡券");
        }
        String requestHash = requestHash(request);
        EnterpriseBatchEntity existing = findExisting(enterpriseId, request.batchNo(),
                request.idempotencyKey(), fileHash);
        if (existing != null) {
            if (fileHash != null && fileHash.equals(existing.getFileHash())) return toResponse(existing, true);
            if (requestHash.equals(existing.getRequestHash())) return toResponse(existing, true);
            throw new BusinessException(ErrorCode.ENTERPRISE_BATCH_CONFLICT);
        }

        LocalDateTime now = now();
        EnterpriseBatchEntity batch = new EnterpriseBatchEntity();
        batch.setEnterpriseId(enterpriseId);
        batch.setBatchNo(request.batchNo().trim());
        batch.setIdempotencyKey(request.idempotencyKey().trim());
        batch.setRequestHash(requestHash);
        batch.setFileHash(fileHash);
        batch.setSourceType(sourceType);
        batch.setStatus("PROCESSING");
        batch.setTotalCount(request.cards().size());
        batch.setSuccessCount(0);
        batch.setFailedCount(0);
        batch.setTotalFaceValue(BigDecimal.ZERO.setScale(2));
        batch.setEstimatedAmount(BigDecimal.ZERO.setScale(2));
        batch.setCreatedBy(createdBy);
        batch.setSubmittedAt(now);
        batch.setUpdatedAt(now);
        batchMapper.insert(batch);

        Set<String> batchHashes = new HashSet<>();
        BigDecimal totalFace = BigDecimal.ZERO.setScale(2);
        BigDecimal amount = BigDecimal.ZERO.setScale(2);
        int success = 0;
        int failed = 0;
        for (int index = 0; index < request.cards().size(); index++) {
            BatchCardRequest card = request.cards().get(index);
            PreparedItem prepared = prepare(card, batchHashes);
            EnterpriseBatchItemEntity item = new EnterpriseBatchItemEntity();
            item.setBatchId(batch.getId());
            item.setRowNo(index + 1);
            item.setProductCode(card.cardProductCode() == null ? "" : card.cardProductCode().trim().toUpperCase(Locale.ROOT));
            item.setFaceValue(normalizeAmount(card.faceValue()));
            item.setUpdatedAt(now);
            if (prepared.failureReason() != null) {
                item.setStatus("FAILED");
                item.setFailureReason(prepared.failureReason());
                item.setCardNoMasked(prepared.masked());
                failed++;
            } else {
                item.setProductId(prepared.productId());
                item.setCardNoEncrypted(cardProtector.encryptCardNo(prepared.cardNo()));
                item.setCardPasswordEncrypted(cardProtector.encryptCardPassword(prepared.password()));
                item.setCardNoHash(prepared.cardHash());
                item.setCardNoMasked(prepared.masked());
                item.setRecoveryRate(prepared.recoveryRate());
                BigDecimal itemAmount = item.getFaceValue().multiply(prepared.recoveryRate())
                        .setScale(2, RoundingMode.HALF_UP);
                item.setEstimatedAmount(itemAmount);
                item.setStatus("ACCEPTED");
                success++;
                amount = amount.add(itemAmount);
            }
            if (item.getFaceValue() != null && item.getFaceValue().signum() > 0) {
                totalFace = totalFace.add(item.getFaceValue());
            }
            itemMapper.insert(item);
        }

        batch.setSuccessCount(success);
        batch.setFailedCount(failed);
        batch.setTotalFaceValue(totalFace);
        batch.setEstimatedAmount(amount);
        batch.setStatus(success == 0 ? "FAILED" : failed == 0 ? "SUCCEEDED" : "PARTIAL_SUCCESS");
        batch.setUpdatedAt(now);
        batchMapper.updateById(batch);
        if (success > 0) createSettlement(batch, amount, now);
        return toResponse(batch, true);
    }

    public PageResponse<BatchResponse> list(Long userId, long page, long pageSize) {
        Long enterpriseId = accessService.requireMember(userId).enterprise().getId();
        Page<EnterpriseBatchEntity> result = batchMapper.selectPage(Page.of(page, pageSize),
                new LambdaQueryWrapper<EnterpriseBatchEntity>()
                        .eq(EnterpriseBatchEntity::getEnterpriseId, enterpriseId)
                        .orderByDesc(EnterpriseBatchEntity::getSubmittedAt));
        return new PageResponse<>(result.getRecords().stream().map(item -> toResponse(item, false)).toList(),
                result.getCurrent(), result.getSize(), result.getTotal());
    }

    public BatchResponse get(Long userId, Long batchId) {
        Long enterpriseId = accessService.requireMember(userId).enterprise().getId();
        EnterpriseBatchEntity batch = requireOwned(enterpriseId, batchId);
        return toResponse(batch, true);
    }

    public String exportCsv(Long userId) {
        Long enterpriseId = accessService.requireMember(userId).enterprise().getId();
        List<EnterpriseBatchEntity> batches = batchMapper.selectList(new LambdaQueryWrapper<EnterpriseBatchEntity>()
                .eq(EnterpriseBatchEntity::getEnterpriseId, enterpriseId)
                .orderByDesc(EnterpriseBatchEntity::getSubmittedAt));
        try {
            StringWriter output = new StringWriter();
            try (CSVPrinter printer = new CSVPrinter(output, CSVFormat.DEFAULT.builder()
                    .setHeader("batchNo", "rowNo", "productCode", "cardNoMasked", "faceValue",
                            "recoveryRate", "estimatedAmount", "status", "failureReason").get())) {
                for (EnterpriseBatchEntity batch : batches) {
                    for (EnterpriseBatchItemEntity item : items(batch.getId())) {
                        printer.printRecord(batch.getBatchNo(), item.getRowNo(), item.getProductCode(),
                                item.getCardNoMasked(), item.getFaceValue(), item.getRecoveryRate(),
                                item.getEstimatedAmount(), item.getStatus(), item.getFailureReason());
                    }
                }
            }
            return "\uFEFF" + output;
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to export enterprise transactions", exception);
        }
    }

    private PreparedItem prepare(BatchCardRequest card, Set<String> batchHashes) {
        if (card.cardProductCode() == null || card.cardProductCode().isBlank()
                || card.cardNo() == null || card.cardPassword() == null
                || card.faceValue() == null || card.faceValue().signum() <= 0) {
            return PreparedItem.failure(mask(card.cardNo()), "必填字段不完整");
        }
        if (hasControl(card.cardNo()) || hasControl(card.cardPassword())) {
            return PreparedItem.failure(mask(card.cardNo()), "卡号或卡密包含不可见字符");
        }
        String cardNo = cardProtector.normalizeCardNo(card.cardNo());
        String password = cardProtector.normalizeCardPassword(card.cardPassword());
        if (cardNo.length() < 6 || password.length() < 4) {
            return PreparedItem.failure(mask(cardNo), "卡号或卡密格式不正确");
        }
        String hash = cardProtector.hashCardNo(cardNo);
        if (!batchHashes.add(hash)) return PreparedItem.failure(cardProtector.maskCardNo(cardNo), "批次内卡号重复");
        long enterpriseDuplicate = itemMapper.selectCount(new LambdaQueryWrapper<EnterpriseBatchItemEntity>()
                .eq(EnterpriseBatchItemEntity::getCardNoHash, hash));
        long personalDuplicate = recoveryCardMapper.selectCount(new LambdaQueryWrapper<RecoveryOrderCardEntity>()
                .eq(RecoveryOrderCardEntity::getCardNoHash, hash));
        if (enterpriseDuplicate + personalDuplicate > 0) {
            return PreparedItem.failure(cardProtector.maskCardNo(cardNo), "卡号已提交");
        }
        EnterpriseBatchPricingService.Pricing pricing = pricingService.price(
                card.cardProductCode(), card.faceValue());
        if (!pricing.available()) return PreparedItem.failure(cardProtector.maskCardNo(cardNo), pricing.failureReason());
        return new PreparedItem(cardNo, password, hash, cardProtector.maskCardNo(cardNo),
                pricing.productId(), pricing.recoveryRate(), null);
    }

    private void createSettlement(EnterpriseBatchEntity batch, BigDecimal amount, LocalDateTime now) {
        EnterpriseSettlementEntity settlement = new EnterpriseSettlementEntity();
        settlement.setEnterpriseId(batch.getEnterpriseId());
        settlement.setBatchId(batch.getId());
        settlement.setSettlementNo("ES" + NO_TIME.format(now)
                + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT));
        settlement.setAmount(amount);
        settlement.setStatus("PENDING");
        settlement.setUpdatedAt(now);
        settlementMapper.insert(settlement);
    }

    private EnterpriseBatchEntity findExisting(Long enterpriseId, String batchNo,
            String idempotencyKey, String fileHash) {
        return batchMapper.selectOne(new LambdaQueryWrapper<EnterpriseBatchEntity>()
                .eq(EnterpriseBatchEntity::getEnterpriseId, enterpriseId)
                .and(wrapper -> wrapper.eq(EnterpriseBatchEntity::getBatchNo, batchNo.trim())
                        .or().eq(EnterpriseBatchEntity::getIdempotencyKey, idempotencyKey.trim())
                        .or(fileHash != null, nested -> nested.eq(EnterpriseBatchEntity::getFileHash, fileHash)))
                .last("LIMIT 1"));
    }

    private EnterpriseBatchEntity requireOwned(Long enterpriseId, Long batchId) {
        EnterpriseBatchEntity batch = batchMapper.selectById(batchId);
        if (batch == null || !enterpriseId.equals(batch.getEnterpriseId())) {
            throw new BusinessException(ErrorCode.ENTERPRISE_BATCH_NOT_FOUND);
        }
        return batch;
    }

    private BatchResponse toResponse(EnterpriseBatchEntity batch, boolean includeItems) {
        List<BatchItemResponse> details = includeItems ? items(batch.getId()).stream()
                .map(item -> new BatchItemResponse(item.getId(), item.getRowNo(), item.getProductCode(),
                        item.getCardNoMasked(), item.getFaceValue(), item.getRecoveryRate(),
                        item.getEstimatedAmount(), item.getStatus(), item.getFailureReason())).toList() : List.of();
        return new BatchResponse(batch.getId(), batch.getEnterpriseId(), batch.getBatchNo(),
                batch.getIdempotencyKey(), batch.getSourceType(), batch.getStatus(), batch.getTotalCount(),
                batch.getSuccessCount(), batch.getFailedCount(), batch.getTotalFaceValue(),
                batch.getEstimatedAmount(), batch.getSubmittedAt(), details);
    }

    private List<EnterpriseBatchItemEntity> items(Long batchId) {
        return itemMapper.selectList(new LambdaQueryWrapper<EnterpriseBatchItemEntity>()
                .eq(EnterpriseBatchItemEntity::getBatchId, batchId)
                .orderByAsc(EnterpriseBatchItemEntity::getRowNo));
    }

    private String requestHash(BatchCreateRequest request) {
        StringBuilder value = new StringBuilder(request.batchNo()).append('|').append(request.idempotencyKey());
        for (BatchCardRequest card : request.cards()) {
            value.append('|').append(card.cardProductCode()).append('|').append(card.cardNo())
                    .append('|').append(card.cardPassword()).append('|').append(card.faceValue());
        }
        return Hashes.sha256(value.toString());
    }

    private String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private BigDecimal normalizeAmount(BigDecimal value) {
        if (value == null) return BigDecimal.ZERO.setScale(2);
        try {
            return value.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            return value.setScale(2, RoundingMode.HALF_UP);
        }
    }

    private void validateEnterpriseId(Long supplied, Long actual) {
        if (supplied != null && !actual.equals(supplied)) throw new BusinessException(ErrorCode.FORBIDDEN);
    }

    private boolean hasControl(String value) {
        return value.codePoints().anyMatch(Character::isISOControl);
    }

    private String mask(String value) {
        if (value == null || value.isBlank()) return null;
        String normalized = value.replaceAll("[\\s-]", "");
        return normalized.length() < 8 ? "****" : normalized.substring(0, 4) + " **** "
                + normalized.substring(normalized.length() - 4);
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), BUSINESS_ZONE_OFFSET);
    }

    private record PreparedItem(String cardNo, String password, String cardHash, String masked,
            Long productId, BigDecimal recoveryRate, String failureReason) {
        static PreparedItem failure(String masked, String reason) {
            return new PreparedItem(null, null, null, masked, null, null, reason);
        }
    }
}
