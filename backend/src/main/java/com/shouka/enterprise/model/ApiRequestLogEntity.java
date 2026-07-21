package com.shouka.enterprise.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("api_request_log")
public class ApiRequestLogEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long enterpriseId;
    private Long apiKeyId;
    private String appKey;
    private String requestMethod;
    private String requestPath;
    private String requestIp;
    private String requestId;
    private Integer responseStatus;
    private String resultCode;
    private Long durationMs;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long value) { id = value; }
    public Long getEnterpriseId() { return enterpriseId; }
    public void setEnterpriseId(Long value) { enterpriseId = value; }
    public Long getApiKeyId() { return apiKeyId; }
    public void setApiKeyId(Long value) { apiKeyId = value; }
    public String getAppKey() { return appKey; }
    public void setAppKey(String value) { appKey = value; }
    public String getRequestMethod() { return requestMethod; }
    public void setRequestMethod(String value) { requestMethod = value; }
    public String getRequestPath() { return requestPath; }
    public void setRequestPath(String value) { requestPath = value; }
    public String getRequestIp() { return requestIp; }
    public void setRequestIp(String value) { requestIp = value; }
    public String getRequestId() { return requestId; }
    public void setRequestId(String value) { requestId = value; }
    public Integer getResponseStatus() { return responseStatus; }
    public void setResponseStatus(Integer value) { responseStatus = value; }
    public String getResultCode() { return resultCode; }
    public void setResultCode(String value) { resultCode = value; }
    public Long getDurationMs() { return durationMs; }
    public void setDurationMs(Long value) { durationMs = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { createdAt = value; }
}
