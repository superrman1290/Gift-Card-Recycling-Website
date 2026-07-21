package com.shouka.enterprise.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("enterprise_batch")
public class EnterpriseBatchEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long enterpriseId;
    private String batchNo;
    private String idempotencyKey;
    private String requestHash;
    private String fileHash;
    private String sourceType;
    private String status;
    private Integer totalCount;
    private Integer successCount;
    private Integer failedCount;
    private BigDecimal totalFaceValue;
    private BigDecimal estimatedAmount;
    private Long createdBy;
    private LocalDateTime submittedAt;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long value) { id = value; }
    public Long getEnterpriseId() { return enterpriseId; }
    public void setEnterpriseId(Long value) { enterpriseId = value; }
    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String value) { batchNo = value; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String value) { idempotencyKey = value; }
    public String getRequestHash() { return requestHash; }
    public void setRequestHash(String value) { requestHash = value; }
    public String getFileHash() { return fileHash; }
    public void setFileHash(String value) { fileHash = value; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String value) { sourceType = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { status = value; }
    public Integer getTotalCount() { return totalCount; }
    public void setTotalCount(Integer value) { totalCount = value; }
    public Integer getSuccessCount() { return successCount; }
    public void setSuccessCount(Integer value) { successCount = value; }
    public Integer getFailedCount() { return failedCount; }
    public void setFailedCount(Integer value) { failedCount = value; }
    public BigDecimal getTotalFaceValue() { return totalFaceValue; }
    public void setTotalFaceValue(BigDecimal value) { totalFaceValue = value; }
    public BigDecimal getEstimatedAmount() { return estimatedAmount; }
    public void setEstimatedAmount(BigDecimal value) { estimatedAmount = value; }
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long value) { createdBy = value; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime value) { submittedAt = value; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer value) { version = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { createdAt = value; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime value) { updatedAt = value; }
}
