package com.shouka.user.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("user_identity_verification")
public class IdentityVerificationEntity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String realName;
    private String idCardNoEncrypted;
    private String idCardNoMasked;
    private Long idCardFrontFileId;
    private Long idCardBackFileId;
    private String status;
    private String rejectReason;
    private Long reviewedBy;
    private LocalDateTime submittedAt;
    private LocalDateTime reviewedAt;
    private Integer version;
    @TableLogic
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getRealName() { return realName; }
    public void setRealName(String realName) { this.realName = realName; }
    public String getIdCardNoEncrypted() { return idCardNoEncrypted; }
    public void setIdCardNoEncrypted(String value) { this.idCardNoEncrypted = value; }
    public String getIdCardNoMasked() { return idCardNoMasked; }
    public void setIdCardNoMasked(String value) { this.idCardNoMasked = value; }
    public Long getIdCardFrontFileId() { return idCardFrontFileId; }
    public void setIdCardFrontFileId(Long value) { this.idCardFrontFileId = value; }
    public Long getIdCardBackFileId() { return idCardBackFileId; }
    public void setIdCardBackFileId(Long value) { this.idCardBackFileId = value; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getRejectReason() { return rejectReason; }
    public void setRejectReason(String value) { this.rejectReason = value; }
    public Long getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(Long reviewedBy) { this.reviewedBy = reviewedBy; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime value) { this.submittedAt = value; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(LocalDateTime value) { this.reviewedAt = value; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
