package com.shouka.user.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("user_payment_account")
public class PaymentAccountEntity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String accountType;
    private String accountName;
    private String accountNoEncrypted;
    private String accountNoHash;
    private String accountNoMasked;
    private Integer isDefault;
    private Integer version;
    @TableLogic
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getAccountType() { return accountType; }
    public void setAccountType(String value) { this.accountType = value; }
    public String getAccountName() { return accountName; }
    public void setAccountName(String value) { this.accountName = value; }
    public String getAccountNoEncrypted() { return accountNoEncrypted; }
    public void setAccountNoEncrypted(String value) { this.accountNoEncrypted = value; }
    public String getAccountNoHash() { return accountNoHash; }
    public void setAccountNoHash(String value) { this.accountNoHash = value; }
    public String getAccountNoMasked() { return accountNoMasked; }
    public void setAccountNoMasked(String value) { this.accountNoMasked = value; }
    public Integer getIsDefault() { return isDefault; }
    public void setIsDefault(Integer value) { this.isDefault = value; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime value) { this.updatedAt = value; }
}
