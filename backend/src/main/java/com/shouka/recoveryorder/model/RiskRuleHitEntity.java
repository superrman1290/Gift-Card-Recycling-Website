package com.shouka.recoveryorder.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("risk_rule_hit")
public class RiskRuleHitEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long riskReviewId;
    private Long orderId;
    private String ruleCode;
    private String riskLevel;
    private String evidence;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public Long getRiskReviewId() { return riskReviewId; }
    public void setRiskReviewId(Long value) { this.riskReviewId = value; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long value) { this.orderId = value; }
    public String getRuleCode() { return ruleCode; }
    public void setRuleCode(String value) { this.ruleCode = value; }
    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String value) { this.riskLevel = value; }
    public String getEvidence() { return evidence; }
    public void setEvidence(String value) { this.evidence = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }
}
