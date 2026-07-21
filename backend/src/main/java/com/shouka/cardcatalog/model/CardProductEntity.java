package com.shouka.cardcatalog.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("card_product")
public class CardProductEntity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long categoryId;
    private String code;
    private String name;
    private String issuer;
    private String description;
    private String imageUrl;
    private String redemptionInstructions;
    private Integer sortOrder;
    private Integer enabled;
    private Integer version;
    @TableLogic
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long value) { this.categoryId = value; }
    public String getCode() { return code; }
    public void setCode(String value) { this.code = value; }
    public String getName() { return name; }
    public void setName(String value) { this.name = value; }
    public String getIssuer() { return issuer; }
    public void setIssuer(String value) { this.issuer = value; }
    public String getDescription() { return description; }
    public void setDescription(String value) { this.description = value; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String value) { this.imageUrl = value; }
    public String getRedemptionInstructions() { return redemptionInstructions; }
    public void setRedemptionInstructions(String value) { this.redemptionInstructions = value; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer value) { this.sortOrder = value; }
    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer value) { this.enabled = value; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer value) { this.version = value; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer value) { this.deleted = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime value) { this.updatedAt = value; }
}
