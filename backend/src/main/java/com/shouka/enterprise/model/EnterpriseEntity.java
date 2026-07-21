package com.shouka.enterprise.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("enterprise")
public class EnterpriseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String enterpriseNo;
    private String name;
    private String unifiedSocialCreditCode;
    private String contactName;
    private String contactMobile;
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
    public void setId(Long value) { id = value; }
    public String getEnterpriseNo() { return enterpriseNo; }
    public void setEnterpriseNo(String value) { enterpriseNo = value; }
    public String getName() { return name; }
    public void setName(String value) { name = value; }
    public String getUnifiedSocialCreditCode() { return unifiedSocialCreditCode; }
    public void setUnifiedSocialCreditCode(String value) { unifiedSocialCreditCode = value; }
    public String getContactName() { return contactName; }
    public void setContactName(String value) { contactName = value; }
    public String getContactMobile() { return contactMobile; }
    public void setContactMobile(String value) { contactMobile = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { status = value; }
    public String getRejectReason() { return rejectReason; }
    public void setRejectReason(String value) { rejectReason = value; }
    public Long getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(Long value) { reviewedBy = value; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime value) { submittedAt = value; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(LocalDateTime value) { reviewedAt = value; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer value) { version = value; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer value) { deleted = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { createdAt = value; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime value) { updatedAt = value; }
}
