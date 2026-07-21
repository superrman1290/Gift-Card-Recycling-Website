package com.shouka.enterprise.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("enterprise_api_key")
public class EnterpriseApiKeyEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long enterpriseId;
    private String name;
    private String appKey;
    private String secretEncrypted;
    private String secretMasked;
    private String status;
    private LocalDateTime lastUsedAt;
    private Long createdBy;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long value) { id = value; }
    public Long getEnterpriseId() { return enterpriseId; }
    public void setEnterpriseId(Long value) { enterpriseId = value; }
    public String getName() { return name; }
    public void setName(String value) { name = value; }
    public String getAppKey() { return appKey; }
    public void setAppKey(String value) { appKey = value; }
    public String getSecretEncrypted() { return secretEncrypted; }
    public void setSecretEncrypted(String value) { secretEncrypted = value; }
    public String getSecretMasked() { return secretMasked; }
    public void setSecretMasked(String value) { secretMasked = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { status = value; }
    public LocalDateTime getLastUsedAt() { return lastUsedAt; }
    public void setLastUsedAt(LocalDateTime value) { lastUsedAt = value; }
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long value) { createdBy = value; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer value) { version = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { createdAt = value; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime value) { updatedAt = value; }
}
