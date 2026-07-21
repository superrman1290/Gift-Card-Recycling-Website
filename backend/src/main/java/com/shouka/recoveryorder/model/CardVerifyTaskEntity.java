package com.shouka.recoveryorder.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("card_verify_task")
public class CardVerifyTaskEntity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String taskNo;
    private String messageId;
    private Long orderId;
    private Long orderCardId;
    private String status;
    private Integer publishAttempts;
    private Integer consumeAttempts;
    private LocalDateTime publishedAt;
    private LocalDateTime lastConsumedAt;
    private LocalDateTime nextRetryAt;
    private LocalDateTime deadLetteredAt;
    private String lastResultCode;
    private String lastError;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public String getTaskNo() { return taskNo; }
    public void setTaskNo(String value) { this.taskNo = value; }
    public String getMessageId() { return messageId; }
    public void setMessageId(String value) { this.messageId = value; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long value) { this.orderId = value; }
    public Long getOrderCardId() { return orderCardId; }
    public void setOrderCardId(Long value) { this.orderCardId = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { this.status = value; }
    public Integer getPublishAttempts() { return publishAttempts; }
    public void setPublishAttempts(Integer value) { this.publishAttempts = value; }
    public Integer getConsumeAttempts() { return consumeAttempts; }
    public void setConsumeAttempts(Integer value) { this.consumeAttempts = value; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public void setPublishedAt(LocalDateTime value) { this.publishedAt = value; }
    public LocalDateTime getLastConsumedAt() { return lastConsumedAt; }
    public void setLastConsumedAt(LocalDateTime value) { this.lastConsumedAt = value; }
    public LocalDateTime getNextRetryAt() { return nextRetryAt; }
    public void setNextRetryAt(LocalDateTime value) { this.nextRetryAt = value; }
    public LocalDateTime getDeadLetteredAt() { return deadLetteredAt; }
    public void setDeadLetteredAt(LocalDateTime value) { this.deadLetteredAt = value; }
    public String getLastResultCode() { return lastResultCode; }
    public void setLastResultCode(String value) { this.lastResultCode = value; }
    public String getLastError() { return lastError; }
    public void setLastError(String value) { this.lastError = value; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer value) { this.version = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime value) { this.updatedAt = value; }
}
