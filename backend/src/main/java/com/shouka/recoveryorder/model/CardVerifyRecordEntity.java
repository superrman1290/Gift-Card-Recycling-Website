package com.shouka.recoveryorder.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("card_verify_record")
public class CardVerifyRecordEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long taskId;
    private String messageId;
    private Long orderId;
    private Long orderCardId;
    private Integer attemptNo;
    private String resultCode;
    private String providerStatus;
    private Boolean retryable;
    private String providerReference;
    private String remark;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public Long getTaskId() { return taskId; }
    public void setTaskId(Long value) { this.taskId = value; }
    public String getMessageId() { return messageId; }
    public void setMessageId(String value) { this.messageId = value; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long value) { this.orderId = value; }
    public Long getOrderCardId() { return orderCardId; }
    public void setOrderCardId(Long value) { this.orderCardId = value; }
    public Integer getAttemptNo() { return attemptNo; }
    public void setAttemptNo(Integer value) { this.attemptNo = value; }
    public String getResultCode() { return resultCode; }
    public void setResultCode(String value) { this.resultCode = value; }
    public String getProviderStatus() { return providerStatus; }
    public void setProviderStatus(String value) { this.providerStatus = value; }
    public Boolean getRetryable() { return retryable; }
    public void setRetryable(Boolean value) { this.retryable = value; }
    public String getProviderReference() { return providerReference; }
    public void setProviderReference(String value) { this.providerReference = value; }
    public String getRemark() { return remark; }
    public void setRemark(String value) { this.remark = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }
}
