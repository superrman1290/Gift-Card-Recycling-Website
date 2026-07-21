package com.shouka.inventory.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("card_inventory")
public class CardInventoryEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String inventoryNo;
    private Long orderId;
    private Long orderCardId;
    private Long productId;
    private BigDecimal faceValue;
    private BigDecimal acquisitionCost;
    private String status;
    private LocalDateTime acquiredAt;
    private LocalDateTime lockedAt;
    private LocalDateTime soldAt;
    private LocalDateTime invalidAt;
    private LocalDateTime expiredAt;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public String getInventoryNo() { return inventoryNo; }
    public void setInventoryNo(String value) { this.inventoryNo = value; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long value) { this.orderId = value; }
    public Long getOrderCardId() { return orderCardId; }
    public void setOrderCardId(Long value) { this.orderCardId = value; }
    public Long getProductId() { return productId; }
    public void setProductId(Long value) { this.productId = value; }
    public BigDecimal getFaceValue() { return faceValue; }
    public void setFaceValue(BigDecimal value) { this.faceValue = value; }
    public BigDecimal getAcquisitionCost() { return acquisitionCost; }
    public void setAcquisitionCost(BigDecimal value) { this.acquisitionCost = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { this.status = value; }
    public LocalDateTime getAcquiredAt() { return acquiredAt; }
    public void setAcquiredAt(LocalDateTime value) { this.acquiredAt = value; }
    public LocalDateTime getLockedAt() { return lockedAt; }
    public void setLockedAt(LocalDateTime value) { this.lockedAt = value; }
    public LocalDateTime getSoldAt() { return soldAt; }
    public void setSoldAt(LocalDateTime value) { this.soldAt = value; }
    public LocalDateTime getInvalidAt() { return invalidAt; }
    public void setInvalidAt(LocalDateTime value) { this.invalidAt = value; }
    public LocalDateTime getExpiredAt() { return expiredAt; }
    public void setExpiredAt(LocalDateTime value) { this.expiredAt = value; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer value) { this.version = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime value) { this.updatedAt = value; }
}
