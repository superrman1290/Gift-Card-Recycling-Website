package com.shouka.quotation.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("card_recovery_rate_history")
public class RecoveryRateHistoryEntity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long recoveryRateId;
    private Long productId;
    private Long denominationId;
    private BigDecimal oldRate;
    private BigDecimal newRate;
    private Long changedBy;
    private String changeReason;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public Long getRecoveryRateId() { return recoveryRateId; }
    public void setRecoveryRateId(Long value) { this.recoveryRateId = value; }
    public Long getProductId() { return productId; }
    public void setProductId(Long value) { this.productId = value; }
    public Long getDenominationId() { return denominationId; }
    public void setDenominationId(Long value) { this.denominationId = value; }
    public BigDecimal getOldRate() { return oldRate; }
    public void setOldRate(BigDecimal value) { this.oldRate = value; }
    public BigDecimal getNewRate() { return newRate; }
    public void setNewRate(BigDecimal value) { this.newRate = value; }
    public Long getChangedBy() { return changedBy; }
    public void setChangedBy(Long value) { this.changedBy = value; }
    public String getChangeReason() { return changeReason; }
    public void setChangeReason(String value) { this.changeReason = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }
}
