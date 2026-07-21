package com.shouka.recoveryorder.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("recovery_order")
public class RecoveryOrderEntity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long userId;
    private Long quoteId;
    private Long productId;
    private Long denominationId;
    private Long paymentAccountId;
    private BigDecimal faceValue;
    private Integer quantity;
    private BigDecimal totalFaceValue;
    private BigDecimal recoveryRate;
    private BigDecimal estimatedAmount;
    private String sourceType;
    private String sourceDescription;
    private String submissionIpHash;
    private String deviceFingerprintHash;
    private String status;
    private LocalDateTime submittedAt;
    private Integer version;
    @TableLogic
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String value) { this.orderNo = value; }
    public Long getUserId() { return userId; }
    public void setUserId(Long value) { this.userId = value; }
    public Long getQuoteId() { return quoteId; }
    public void setQuoteId(Long value) { this.quoteId = value; }
    public Long getProductId() { return productId; }
    public void setProductId(Long value) { this.productId = value; }
    public Long getDenominationId() { return denominationId; }
    public void setDenominationId(Long value) { this.denominationId = value; }
    public Long getPaymentAccountId() { return paymentAccountId; }
    public void setPaymentAccountId(Long value) { this.paymentAccountId = value; }
    public BigDecimal getFaceValue() { return faceValue; }
    public void setFaceValue(BigDecimal value) { this.faceValue = value; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer value) { this.quantity = value; }
    public BigDecimal getTotalFaceValue() { return totalFaceValue; }
    public void setTotalFaceValue(BigDecimal value) { this.totalFaceValue = value; }
    public BigDecimal getRecoveryRate() { return recoveryRate; }
    public void setRecoveryRate(BigDecimal value) { this.recoveryRate = value; }
    public BigDecimal getEstimatedAmount() { return estimatedAmount; }
    public void setEstimatedAmount(BigDecimal value) { this.estimatedAmount = value; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String value) { this.sourceType = value; }
    public String getSourceDescription() { return sourceDescription; }
    public void setSourceDescription(String value) { this.sourceDescription = value; }
    public String getSubmissionIpHash() { return submissionIpHash; }
    public void setSubmissionIpHash(String value) { this.submissionIpHash = value; }
    public String getDeviceFingerprintHash() { return deviceFingerprintHash; }
    public void setDeviceFingerprintHash(String value) { this.deviceFingerprintHash = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { this.status = value; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime value) { this.submittedAt = value; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer value) { this.version = value; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer value) { this.deleted = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime value) { this.updatedAt = value; }
}
