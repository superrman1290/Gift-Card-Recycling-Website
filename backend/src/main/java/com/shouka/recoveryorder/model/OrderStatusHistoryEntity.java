package com.shouka.recoveryorder.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("order_status_history")
public class OrderStatusHistoryEntity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private String oldStatus;
    private String newStatus;
    private String operationType;
    private String operatorType;
    private Long operatorId;
    private String remark;
    private String requestId;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long value) { this.orderId = value; }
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
    public String getRequestId() { return requestId; }
    public void setRequestId(String value) { this.requestId = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }
}
