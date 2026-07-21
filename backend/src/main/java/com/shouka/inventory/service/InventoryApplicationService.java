package com.shouka.inventory.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shouka.cardcatalog.mapper.CardProductMapper;
import com.shouka.cardcatalog.model.CardProductEntity;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.common.response.PageResponse;
import com.shouka.inventory.domain.InventoryStatus;
import com.shouka.inventory.dto.InventoryDtos.InventoryHistoryResponse;
import com.shouka.inventory.dto.InventoryDtos.InventoryResponse;
import com.shouka.inventory.dto.InventoryDtos.InventoryStatusRequest;
import com.shouka.inventory.mapper.CardInventoryMapper;
import com.shouka.inventory.mapper.InventoryStatusHistoryMapper;
import com.shouka.inventory.model.CardInventoryEntity;
import com.shouka.inventory.model.InventoryStatusHistoryEntity;
import com.shouka.recoveryorder.domain.OrderStatus;
import com.shouka.recoveryorder.mapper.RecoveryOrderCardMapper;
import com.shouka.recoveryorder.mapper.RecoveryOrderMapper;
import com.shouka.recoveryorder.model.RecoveryOrderCardEntity;
import com.shouka.recoveryorder.model.RecoveryOrderEntity;
import com.shouka.recoveryorder.service.RecoveryOrderStatusService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryApplicationService {
    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);
    private static final DateTimeFormatter NUMBER_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final CardInventoryMapper inventoryMapper;
    private final InventoryStatusHistoryMapper historyMapper;
    private final RecoveryOrderMapper orderMapper;
    private final RecoveryOrderCardMapper cardMapper;
    private final CardProductMapper productMapper;
    private final RecoveryOrderStatusService orderStatusService;
    private final InventoryStatusMachine statusMachine;
    private final Clock clock;

    public InventoryApplicationService(
            CardInventoryMapper inventoryMapper,
            InventoryStatusHistoryMapper historyMapper,
            RecoveryOrderMapper orderMapper,
            RecoveryOrderCardMapper cardMapper,
            CardProductMapper productMapper,
            RecoveryOrderStatusService orderStatusService,
            InventoryStatusMachine statusMachine,
            Clock clock) {
        this.inventoryMapper = inventoryMapper;
        this.historyMapper = historyMapper;
        this.orderMapper = orderMapper;
        this.cardMapper = cardMapper;
        this.productMapper = productMapper;
        this.orderStatusService = orderStatusService;
        this.statusMachine = statusMachine;
        this.clock = clock;
    }

    /** Stocks every verified card exactly once after a successful payment. */
    @Transactional
    public void stockPaidOrder(Long orderId, BigDecimal settlementAmount) {
        RecoveryOrderEntity order = orderMapper.selectByIdForUpdate(orderId);
        if (order == null) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (!OrderStatus.PAID.name().equals(order.getStatus())) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_CONFLICT);
        }
        List<RecoveryOrderCardEntity> cards = cardMapper.selectList(
                new LambdaQueryWrapper<RecoveryOrderCardEntity>()
                        .eq(RecoveryOrderCardEntity::getOrderId, orderId)
                        .orderByAsc(RecoveryOrderCardEntity::getId));
        if (cards.isEmpty() || cards.stream().anyMatch(card -> !"VERIFIED".equals(card.getStatus()))) {
            throw new BusinessException(ErrorCode.SETTLEMENT_STATUS_CONFLICT);
        }
        long existing = inventoryMapper.selectCount(new LambdaQueryWrapper<CardInventoryEntity>()
                .eq(CardInventoryEntity::getOrderId, orderId));
        if (existing != 0) {
            if (existing != cards.size()) {
                throw new BusinessException(ErrorCode.INVENTORY_STATUS_CONFLICT);
            }
            completeOrder(orderId);
            return;
        }

        LocalDateTime now = now();
        BigDecimal baseCost = settlementAmount.divide(
                BigDecimal.valueOf(cards.size()), 2, RoundingMode.DOWN);
        BigDecimal allocated = BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
        for (int index = 0; index < cards.size(); index++) {
            RecoveryOrderCardEntity card = cards.get(index);
            BigDecimal cost = index == cards.size() - 1
                    ? settlementAmount.subtract(allocated)
                    : baseCost;
            allocated = allocated.add(cost);

            CardInventoryEntity inventory = new CardInventoryEntity();
            inventory.setInventoryNo(newBusinessNo("IV", now));
            inventory.setOrderId(orderId);
            inventory.setOrderCardId(card.getId());
            inventory.setProductId(card.getProductId());
            inventory.setFaceValue(card.getFaceValue());
            inventory.setAcquisitionCost(cost);
            inventory.setStatus(InventoryStatus.PENDING.name());
            inventory.setAcquiredAt(now);
            inventory.setUpdatedAt(now);
            inventoryMapper.insert(inventory);
            insertHistory(inventory.getId(), null, InventoryStatus.PENDING,
                    "INVENTORY_CREATED", "SYSTEM", null, "支付成功，创建库存记录", now);
            transition(inventory, InventoryStatus.AVAILABLE,
                    "INVENTORY_AVAILABLE", "SYSTEM", null, "已完成入库，可用于后续销售", now);
        }
        completeOrder(orderId);
    }

    /** Lists inventory using optional state, product and order filters. */
    public PageResponse<InventoryResponse> list(
            String status, Long productId, Long orderId, long page, long pageSize) {
        validateStatus(status);
        Page<CardInventoryEntity> result = inventoryMapper.selectPage(
                Page.of(page, pageSize),
                new LambdaQueryWrapper<CardInventoryEntity>()
                        .eq(status != null && !status.isBlank(), CardInventoryEntity::getStatus, status)
                        .eq(productId != null, CardInventoryEntity::getProductId, productId)
                        .eq(orderId != null, CardInventoryEntity::getOrderId, orderId)
                        .orderByDesc(CardInventoryEntity::getAcquiredAt)
                        .orderByDesc(CardInventoryEntity::getId));
        return new PageResponse<>(result.getRecords().stream()
                .map(item -> toResponse(item, false)).toList(),
                result.getCurrent(), result.getSize(), result.getTotal());
    }

    /** Returns one inventory item with immutable state history. */
    public InventoryResponse get(Long inventoryId) {
        CardInventoryEntity inventory = inventoryMapper.selectById(inventoryId);
        if (inventory == null) {
            throw new BusinessException(ErrorCode.INVENTORY_NOT_FOUND);
        }
        return toResponse(inventory, true);
    }

    /** Applies one serialized administrative inventory state transition. */
    @Transactional
    public InventoryResponse updateStatus(
            Long inventoryId, Long operatorId, InventoryStatusRequest request) {
        CardInventoryEntity inventory = inventoryMapper.selectByIdForUpdate(inventoryId);
        if (inventory == null) {
            throw new BusinessException(ErrorCode.INVENTORY_NOT_FOUND);
        }
        InventoryStatus current = InventoryStatus.valueOf(inventory.getStatus());
        InventoryStatus target = InventoryStatus.valueOf(request.status());
        if (current == target) {
            return toResponse(inventory, true);
        }
        statusMachine.requireTransition(current, target);
        LocalDateTime now = now();
        transition(inventory, target, "INVENTORY_STATUS_UPDATED",
                "ADMIN", operatorId, defaultRemark(request.remark(), target), now);
        return toResponse(inventory, true);
    }

    private void completeOrder(Long orderId) {
        orderStatusService.transition(orderId, OrderStatus.INVENTORIED,
                "SYSTEM", null, "INVENTORY_STOCKED", "全部已验卡卡券完成入库");
        orderStatusService.transition(orderId, OrderStatus.COMPLETED,
                "SYSTEM", null, "ORDER_COMPLETED", "结算支付与库存入库全部完成");
    }

    private void transition(
            CardInventoryEntity inventory,
            InventoryStatus target,
            String operationType,
            String operatorType,
            Long operatorId,
            String remark,
            LocalDateTime now) {
        InventoryStatus current = InventoryStatus.valueOf(inventory.getStatus());
        if (current != target) {
            statusMachine.requireTransition(current, target);
        }
        inventory.setStatus(target.name());
        if (target == InventoryStatus.AVAILABLE) {
            inventory.setLockedAt(null);
        } else if (target == InventoryStatus.LOCKED) {
            inventory.setLockedAt(now);
        } else if (target == InventoryStatus.SOLD) {
            inventory.setSoldAt(now);
        } else if (target == InventoryStatus.INVALID) {
            inventory.setInvalidAt(now);
        } else if (target == InventoryStatus.EXPIRED) {
            inventory.setExpiredAt(now);
        }
        inventory.setUpdatedAt(now);
        inventoryMapper.updateById(inventory);
        insertHistory(inventory.getId(), current, target,
                operationType, operatorType, operatorId, remark, now);
    }

    private void insertHistory(
            Long inventoryId,
            InventoryStatus oldStatus,
            InventoryStatus newStatus,
            String operationType,
            String operatorType,
            Long operatorId,
            String remark,
            LocalDateTime now) {
        InventoryStatusHistoryEntity history = new InventoryStatusHistoryEntity();
        history.setInventoryId(inventoryId);
        history.setOldStatus(oldStatus == null ? null : oldStatus.name());
        history.setNewStatus(newStatus.name());
        history.setOperationType(operationType);
        history.setOperatorType(operatorType);
        history.setOperatorId(operatorId);
        history.setRemark(remark);
        history.setCreatedAt(now);
        historyMapper.insert(history);
    }

    private InventoryResponse toResponse(CardInventoryEntity inventory, boolean includeHistory) {
        RecoveryOrderEntity order = orderMapper.selectById(inventory.getOrderId());
        RecoveryOrderCardEntity card = cardMapper.selectById(inventory.getOrderCardId());
        CardProductEntity product = productMapper.selectById(inventory.getProductId());
        List<InventoryHistoryResponse> history = includeHistory
                ? historyMapper.selectList(new LambdaQueryWrapper<InventoryStatusHistoryEntity>()
                        .eq(InventoryStatusHistoryEntity::getInventoryId, inventory.getId())
                        .orderByAsc(InventoryStatusHistoryEntity::getCreatedAt)
                        .orderByAsc(InventoryStatusHistoryEntity::getId))
                        .stream().map(item -> new InventoryHistoryResponse(
                                item.getId(), item.getOldStatus(), item.getNewStatus(),
                                item.getOperationType(), item.getOperatorType(), item.getOperatorId(),
                                item.getRemark(), item.getCreatedAt())).toList()
                : List.of();
        return new InventoryResponse(
                inventory.getId(), inventory.getInventoryNo(), inventory.getOrderId(),
                order == null ? null : order.getOrderNo(), inventory.getOrderCardId(),
                card == null ? null : card.getCardNoMasked(), inventory.getProductId(),
                product == null ? null : product.getCode(), product == null ? null : product.getName(),
                inventory.getFaceValue(), inventory.getAcquisitionCost(), inventory.getStatus(),
                inventory.getAcquiredAt(), inventory.getLockedAt(), inventory.getSoldAt(),
                inventory.getInvalidAt(), inventory.getExpiredAt(), inventory.getUpdatedAt(), history);
    }

    private void validateStatus(String status) {
        if (status == null || status.isBlank()) {
            return;
        }
        try {
            InventoryStatus.valueOf(status);
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "库存状态不正确");
        }
    }

    private String defaultRemark(String remark, InventoryStatus target) {
        return remark == null || remark.isBlank()
                ? "库存状态更新为 " + target.name()
                : remark.trim();
    }

    private String newBusinessNo(String prefix, LocalDateTime now) {
        return prefix + NUMBER_TIME_FORMAT.format(now)
                + UUID.randomUUID().toString().replace("-", "")
                        .substring(0, 12).toUpperCase(Locale.ROOT);
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), BUSINESS_ZONE_OFFSET);
    }
}
