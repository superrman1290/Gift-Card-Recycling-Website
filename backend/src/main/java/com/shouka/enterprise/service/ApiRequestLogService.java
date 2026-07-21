package com.shouka.enterprise.service;

import com.shouka.common.util.RequestIds;
import com.shouka.enterprise.mapper.ApiRequestLogMapper;
import com.shouka.enterprise.mapper.EnterpriseApiKeyMapper;
import com.shouka.enterprise.model.EnterpriseApiKeyEntity;
import com.shouka.enterprise.model.ApiRequestLogEntity;
import com.shouka.enterprise.security.EnterpriseApiPrincipal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ApiRequestLogService {
    private static final Logger LOGGER = LoggerFactory.getLogger(ApiRequestLogService.class);
    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);
    private final ApiRequestLogMapper mapper;
    private final EnterpriseApiKeyMapper apiKeyMapper;
    private final Clock clock;

    public ApiRequestLogService(ApiRequestLogMapper mapper, EnterpriseApiKeyMapper apiKeyMapper, Clock clock) {
        this.mapper = mapper;
        this.apiKeyMapper = apiKeyMapper;
        this.clock = clock;
    }

    public void record(EnterpriseApiPrincipal principal, String appKey, String method, String path,
            String ip, int status, String resultCode, long durationMs) {
        try {
            EnterpriseApiKeyEntity resolvedKey = principal == null && appKey != null
                    ? apiKeyMapper.selectOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<EnterpriseApiKeyEntity>()
                            .eq(EnterpriseApiKeyEntity::getAppKey, appKey))
                    : null;
            ApiRequestLogEntity log = new ApiRequestLogEntity();
            log.setEnterpriseId(principal != null ? principal.enterpriseId()
                    : resolvedKey == null ? null : resolvedKey.getEnterpriseId());
            log.setApiKeyId(principal != null ? principal.apiKeyId()
                    : resolvedKey == null ? null : resolvedKey.getId());
            log.setAppKey(appKey);
            log.setRequestMethod(method);
            log.setRequestPath(path);
            log.setRequestIp(ip);
            log.setRequestId(RequestIds.current());
            log.setResponseStatus(status);
            log.setResultCode(resultCode);
            log.setDurationMs(durationMs);
            log.setCreatedAt(LocalDateTime.ofInstant(clock.instant(), BUSINESS_ZONE_OFFSET));
            mapper.insert(log);
        } catch (RuntimeException exception) {
            LOGGER.error("enterprise_api_log_failed requestId={}", RequestIds.current(), exception);
        }
    }
}
