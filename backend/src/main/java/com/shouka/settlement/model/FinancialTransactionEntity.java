package com.shouka.settlement.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("financial_transaction")
public class FinancialTransactionEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String transactionNo;
    private Long settlementId;
    private Long paymentRequestId;
    private Long orderId;
    private Long userId;
    private String transactionType;
    private String direction;
    private BigDecimal amount;
    private String status;
    private String providerTransactionNo;
    private LocalDateTime occurredAt;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public String getTransactionNo() { return transactionNo; }
    public void setTransactionNo(String value) { this.transactionNo = value; }
    public Long getSettlementId() { return settlementId; }
    public void setSettlementId(Long value) { this.settlementId = value; }
    public Long getPaymentRequestId() { return paymentRequestId; }
    public void setPaymentRequestId(Long value) { this.paymentRequestId = value; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long value) { this.orderId = value; }
    public Long getUserId() { return userId; }
    public void setUserId(Long value) { this.userId = value; }
    public String getTransactionType() { return transactionType; }
    public void setTransactionType(String value) { this.transactionType = value; }
    public String getDirection() { return direction; }
    public void setDirection(String value) { this.direction = value; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal value) { this.amount = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { this.status = value; }
    public String getProviderTransactionNo() { return providerTransactionNo; }
    public void setProviderTransactionNo(String value) { this.providerTransactionNo = value; }
    public LocalDateTime getOccurredAt() { return occurredAt; }
    public void setOccurredAt(LocalDateTime value) { this.occurredAt = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }
}
