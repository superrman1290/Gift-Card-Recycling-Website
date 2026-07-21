package com.shouka.inventory.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.shouka.cardcatalog.mapper.CardProductMapper;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.inventory.dto.InventoryDtos.InventoryStatusRequest;
import com.shouka.inventory.mapper.CardInventoryMapper;
import com.shouka.inventory.mapper.InventoryStatusHistoryMapper;
import com.shouka.inventory.model.CardInventoryEntity;
import com.shouka.recoveryorder.mapper.RecoveryOrderCardMapper;
import com.shouka.recoveryorder.mapper.RecoveryOrderMapper;
import com.shouka.recoveryorder.service.RecoveryOrderStatusService;
import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class InventoryApplicationServiceTest {
    @Mock private CardInventoryMapper inventoryMapper;
    @Mock private InventoryStatusHistoryMapper historyMapper;
    @Mock private RecoveryOrderMapper orderMapper;
    @Mock private RecoveryOrderCardMapper cardMapper;
    @Mock private CardProductMapper productMapper;
    @Mock private RecoveryOrderStatusService orderStatusService;

    @Test
    void rejectsReturningSoldInventoryToAvailable() {
        CardInventoryEntity inventory = new CardInventoryEntity();
        inventory.setStatus("SOLD");
        when(inventoryMapper.selectByIdForUpdate(17L)).thenReturn(inventory);
        InventoryApplicationService service = new InventoryApplicationService(
                inventoryMapper, historyMapper, orderMapper, cardMapper, productMapper,
                orderStatusService, new InventoryStatusMachine(), Clock.systemUTC());

        assertThatThrownBy(() -> service.updateStatus(
                17L, 9L, new InventoryStatusRequest("AVAILABLE", "不可回退")))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> org.assertj.core.api.Assertions.assertThat(exception.getErrorCode())
                                .isEqualTo(ErrorCode.INVENTORY_STATUS_CONFLICT));
    }
}
