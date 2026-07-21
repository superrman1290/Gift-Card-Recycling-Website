package com.shouka.settlement.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("payment_status_history")
public class PaymentStatusHistoryEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long paymentRequestId;
    private String oldStatus;
    private String newStatus;
    private String providerStatus;
    private String failureCode;
    private String remark;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public Long getPaymentRequestId() { return paymentRequestId; }
    public void setPaymentRequestId(Long value) { this.paymentRequestId = value; }
    public String getOldStatus() { return oldStatus; }
    public void setOldStatus(String value) { this.oldStatus = value; }
    public String getNewStatus() { return newStatus; }
    public void setNewStatus(String value) { this.newStatus = value; }
    public String getProviderStatus() { return providerStatus; }
    public void setProviderStatus(String value) { this.providerStatus = value; }
    public String getFailureCode() { return failureCode; }
    public void setFailureCode(String value) { this.failureCode = value; }
    public String getRemark() { return remark; }
    public void setRemark(String value) { this.remark = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }
}
