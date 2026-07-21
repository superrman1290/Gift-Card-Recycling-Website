package com.shouka.settlement.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("reconciliation_record")
public class ReconciliationRecordEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String reconciliationNo;
    private Long settlementId;
    private Long paymentRequestId;
    private BigDecimal expectedAmount;
    private BigDecimal actualAmount;
    private BigDecimal differenceAmount;
    private String status;
    private LocalDateTime checkedAt;
    private String remark;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public String getReconciliationNo() { return reconciliationNo; }
    public void setReconciliationNo(String value) { this.reconciliationNo = value; }
    public Long getSettlementId() { return settlementId; }
    public void setSettlementId(Long value) { this.settlementId = value; }
    public Long getPaymentRequestId() { return paymentRequestId; }
    public void setPaymentRequestId(Long value) { this.paymentRequestId = value; }
    public BigDecimal getExpectedAmount() { return expectedAmount; }
    public void setExpectedAmount(BigDecimal value) { this.expectedAmount = value; }
    public BigDecimal getActualAmount() { return actualAmount; }
    public void setActualAmount(BigDecimal value) { this.actualAmount = value; }
    public BigDecimal getDifferenceAmount() { return differenceAmount; }
    public void setDifferenceAmount(BigDecimal value) { this.differenceAmount = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { this.status = value; }
    public LocalDateTime getCheckedAt() { return checkedAt; }
    public void setCheckedAt(LocalDateTime value) { this.checkedAt = value; }
    public String getRemark() { return remark; }
    public void setRemark(String value) { this.remark = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }
}
