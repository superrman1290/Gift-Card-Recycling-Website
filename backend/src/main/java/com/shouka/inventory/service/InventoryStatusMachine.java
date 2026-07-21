package com.shouka.inventory.service;

import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.inventory.domain.InventoryStatus;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class InventoryStatusMachine {
    private final Map<InventoryStatus, EnumSet<InventoryStatus>> transitions =
            new EnumMap<>(InventoryStatus.class);

    public InventoryStatusMachine() {
        allow(InventoryStatus.PENDING, InventoryStatus.AVAILABLE, InventoryStatus.INVALID);
        allow(InventoryStatus.AVAILABLE,
                InventoryStatus.LOCKED, InventoryStatus.SOLD,
                InventoryStatus.INVALID, InventoryStatus.EXPIRED);
        allow(InventoryStatus.LOCKED,
                InventoryStatus.AVAILABLE, InventoryStatus.SOLD,
                InventoryStatus.INVALID, InventoryStatus.EXPIRED);
    }

    public void requireTransition(InventoryStatus current, InventoryStatus target) {
        if (!transitions.getOrDefault(current, EnumSet.noneOf(InventoryStatus.class)).contains(target)) {
            throw new BusinessException(ErrorCode.INVENTORY_STATUS_CONFLICT);
        }
    }

    private void allow(InventoryStatus current, InventoryStatus... targets) {
        transitions.put(current, EnumSet.of(targets[0], targets));
    }
}
