package com.shouka.recoveryorder.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("recovery_order_card")
public class RecoveryOrderCardEntity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Long productId;
    private String cardNoEncrypted;
    private String cardPasswordEncrypted;
    private String cardNoHash;
    private String cardNoMasked;
    private BigDecimal faceValue;
    private String status;
    private Integer version;
    @TableLogic
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long value) { this.orderId = value; }
    public Long getProductId() { return productId; }
    public void setProductId(Long value) { this.productId = value; }
    public String getCardNoEncrypted() { return cardNoEncrypted; }
    public void setCardNoEncrypted(String value) { this.cardNoEncrypted = value; }
    public String getCardPasswordEncrypted() { return cardPasswordEncrypted; }
    public void setCardPasswordEncrypted(String value) { this.cardPasswordEncrypted = value; }
    public String getCardNoHash() { return cardNoHash; }
    public void setCardNoHash(String value) { this.cardNoHash = value; }
    public String getCardNoMasked() { return cardNoMasked; }
    public void setCardNoMasked(String value) { this.cardNoMasked = value; }
    public BigDecimal getFaceValue() { return faceValue; }
    public void setFaceValue(BigDecimal value) { this.faceValue = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { this.status = value; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer value) { this.version = value; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer value) { this.deleted = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime value) { this.updatedAt = value; }
}
