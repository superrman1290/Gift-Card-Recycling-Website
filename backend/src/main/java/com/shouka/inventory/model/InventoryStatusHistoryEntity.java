package com.shouka.inventory.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("inventory_status_history")
public class InventoryStatusHistoryEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long inventoryId;
    private String oldStatus;
    private String newStatus;
    private String operationType;
    private String operatorType;
    private Long operatorId;
    private String remark;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public Long getInventoryId() { return inventoryId; }
    public void setInventoryId(Long value) { this.inventoryId = value; }
    public String getOldStatus() { return oldStatus; }
    public void setOldStatus(String value) { this.oldStatus = value; }
    public String getNewStatus() { return newStatus; }
    public void setNewStatus(String value) { this.newStatus = value; }
    public String getOperationType() { return operationType; }
    public void setOperationType(String value) { this.operationType = value; }
    public String getOperatorType() { return operatorType; }
    public void setOperatorType(String value) { this.operatorType = value; }
    public Long getOperatorId() { return operatorId; }
    public void setOperatorId(Long value) { this.operatorId = value; }
    public String getRemark() { return remark; }
    public void setRemark(String value) { this.remark = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }
}
