package com.shouka.recoveryorder.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("risk_review")
public class RiskReviewEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private String riskLevel;
    private String status;
    private String decision;
    private Integer score;
    private Long reviewerId;
    private LocalDateTime reviewedAt;
    private String remark;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long value) { this.orderId = value; }
    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String value) { this.riskLevel = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { this.status = value; }
    public String getDecision() { return decision; }
    public void setDecision(String value) { this.decision = value; }
    public Integer getScore() { return score; }
    public void setScore(Integer value) { this.score = value; }
    public Long getReviewerId() { return reviewerId; }
    public void setReviewerId(Long value) { this.reviewerId = value; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(LocalDateTime value) { this.reviewedAt = value; }
    public String getRemark() { return remark; }
    public void setRemark(String value) { this.remark = value; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer value) { this.version = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime value) { this.updatedAt = value; }
}
