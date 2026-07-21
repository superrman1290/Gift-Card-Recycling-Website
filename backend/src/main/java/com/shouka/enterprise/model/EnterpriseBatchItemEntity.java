package com.shouka.enterprise.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("enterprise_batch_item")
public class EnterpriseBatchItemEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long batchId;
    private Integer rowNo;
    private Long productId;
    private String productCode;
    private String cardNoEncrypted;
    private String cardPasswordEncrypted;
    private String cardNoHash;
    private String cardNoMasked;
    private BigDecimal faceValue;
    private BigDecimal recoveryRate;
    private BigDecimal estimatedAmount;
    private String status;
    private String failureReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long value) { id = value; }
    public Long getBatchId() { return batchId; }
    public void setBatchId(Long value) { batchId = value; }
    public Integer getRowNo() { return rowNo; }
    public void setRowNo(Integer value) { rowNo = value; }
    public Long getProductId() { return productId; }
    public void setProductId(Long value) { productId = value; }
    public String getProductCode() { return productCode; }
    public void setProductCode(String value) { productCode = value; }
    public String getCardNoEncrypted() { return cardNoEncrypted; }
    public void setCardNoEncrypted(String value) { cardNoEncrypted = value; }
    public String getCardPasswordEncrypted() { return cardPasswordEncrypted; }
    public void setCardPasswordEncrypted(String value) { cardPasswordEncrypted = value; }
    public String getCardNoHash() { return cardNoHash; }
    public void setCardNoHash(String value) { cardNoHash = value; }
    public String getCardNoMasked() { return cardNoMasked; }
    public void setCardNoMasked(String value) { cardNoMasked = value; }
    public BigDecimal getFaceValue() { return faceValue; }
    public void setFaceValue(BigDecimal value) { faceValue = value; }
    public BigDecimal getRecoveryRate() { return recoveryRate; }
    public void setRecoveryRate(BigDecimal value) { recoveryRate = value; }
    public BigDecimal getEstimatedAmount() { return estimatedAmount; }
    public void setEstimatedAmount(BigDecimal value) { estimatedAmount = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { status = value; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String value) { failureReason = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { createdAt = value; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime value) { updatedAt = value; }
}
