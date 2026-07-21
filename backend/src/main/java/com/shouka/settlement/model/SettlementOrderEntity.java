package com.shouka.settlement.model;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("settlement_order")
public class SettlementOrderEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String settlementNo;
    private Long orderId;
    private Long userId;
    private Long paymentAccountId;
    private String paymentAccountType;
    private String paymentAccountMasked;
    private BigDecimal amount;
    private String status;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String failureCode;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String failureReason;
    private LocalDateTime paidAt;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public String getSettlementNo() { return settlementNo; }
    public void setSettlementNo(String value) { this.settlementNo = value; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long value) { this.orderId = value; }
    public Long getUserId() { return userId; }
    public void setUserId(Long value) { this.userId = value; }
    public Long getPaymentAccountId() { return paymentAccountId; }
    public void setPaymentAccountId(Long value) { this.paymentAccountId = value; }
    public String getPaymentAccountType() { return paymentAccountType; }
    public void setPaymentAccountType(String value) { this.paymentAccountType = value; }
    public String getPaymentAccountMasked() { return paymentAccountMasked; }
    public void setPaymentAccountMasked(String value) { this.paymentAccountMasked = value; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal value) { this.amount = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { this.status = value; }
    public String getFailureCode() { return failureCode; }
    public void setFailureCode(String value) { this.failureCode = value; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String value) { this.failureReason = value; }
    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime value) { this.paidAt = value; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer value) { this.version = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime value) { this.updatedAt = value; }
}
