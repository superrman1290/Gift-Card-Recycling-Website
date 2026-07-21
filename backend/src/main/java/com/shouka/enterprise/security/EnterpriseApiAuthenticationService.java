package com.shouka.enterprise.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shouka.common.config.AppProperties;
import com.shouka.common.encryption.SensitiveDataCipher;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.enterprise.mapper.EnterpriseApiKeyMapper;
import com.shouka.enterprise.mapper.EnterpriseIpWhitelistMapper;
import com.shouka.enterprise.model.EnterpriseApiKeyEntity;
import com.shouka.enterprise.model.EnterpriseIpWhitelistEntity;
import com.shouka.enterprise.service.EnterpriseAccessService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.stereotype.Service;

@Service
public class EnterpriseApiAuthenticationService {
    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);
    private final EnterpriseApiKeyMapper apiKeyMapper;
    private final EnterpriseIpWhitelistMapper ipMapper;
    private final EnterpriseAccessService accessService;
    private final EnterpriseApiSignatureService signatureService;
    private final EnterpriseApiReplayStore replayStore;
    private final SensitiveDataCipher cipher;
    private final AppProperties properties;
    private final Clock clock;

    public EnterpriseApiAuthenticationService(
            EnterpriseApiKeyMapper apiKeyMapper, EnterpriseIpWhitelistMapper ipMapper,
            EnterpriseAccessService accessService, EnterpriseApiSignatureService signatureService,
            EnterpriseApiReplayStore replayStore, SensitiveDataCipher cipher,
            AppProperties properties, Clock clock) {
        this.apiKeyMapper = apiKeyMapper;
        this.ipMapper = ipMapper;
        this.accessService = accessService;
        this.signatureService = signatureService;
        this.replayStore = replayStore;
        this.cipher = cipher;
        this.properties = properties;
        this.clock = clock;
    }

    public EnterpriseApiPrincipal authenticate(
            String appKey, String timestampValue, String nonce, String suppliedSignature,
            String method, String path, String ipAddress, byte[] body) {
        if (blank(appKey) || blank(timestampValue) || blank(nonce) || blank(suppliedSignature)) {
            throw new BusinessException(ErrorCode.API_SIGNATURE_INVALID);
        }
        EnterpriseApiKeyEntity key = apiKeyMapper.selectOne(new LambdaQueryWrapper<EnterpriseApiKeyEntity>()
                .eq(EnterpriseApiKeyEntity::getAppKey, appKey)
                .eq(EnterpriseApiKeyEntity::getStatus, "ACTIVE"));
        if (key == null) throw new BusinessException(ErrorCode.API_SIGNATURE_INVALID);
        accessService.requireApproved(key.getEnterpriseId());
        long timestamp;
        try {
            timestamp = Long.parseLong(timestampValue);
        } catch (NumberFormatException exception) {
            throw new BusinessException(ErrorCode.API_TIMESTAMP_INVALID);
        }
        long difference = Math.abs(clock.instant().getEpochSecond() - timestamp);
        if (difference > properties.enterpriseApi().timestampToleranceSeconds()) {
            throw new BusinessException(ErrorCode.API_TIMESTAMP_INVALID);
        }
        long allowedIp = ipMapper.selectCount(new LambdaQueryWrapper<EnterpriseIpWhitelistEntity>()
                .eq(EnterpriseIpWhitelistEntity::getEnterpriseId, key.getEnterpriseId())
                .eq(EnterpriseIpWhitelistEntity::getIpAddress, ipAddress));
        if (allowedIp == 0) throw new BusinessException(ErrorCode.API_IP_FORBIDDEN);
        String expected = signatureService.sign(cipher.decrypt(key.getSecretEncrypted()),
                method, path, timestampValue, nonce, body);
        if (!signatureService.matches(expected, suppliedSignature)) {
            throw new BusinessException(ErrorCode.API_SIGNATURE_INVALID);
        }
        Duration nonceTtl = Duration.ofMinutes(properties.enterpriseApi().nonceExpireMinutes());
        if (!replayStore.claimNonce(appKey, nonce, nonceTtl)) {
            throw new BusinessException(ErrorCode.API_NONCE_REPLAYED);
        }
        long minute = Instant.ofEpochSecond(timestamp).getEpochSecond() / 60;
        long count = replayStore.incrementRate(appKey, minute, Duration.ofMinutes(2));
        if (count > properties.enterpriseApi().rateLimitPerMinute()) {
            throw new BusinessException(ErrorCode.ENTERPRISE_API_RATE_LIMITED);
        }
        key.setLastUsedAt(LocalDateTime.ofInstant(clock.instant(), BUSINESS_ZONE_OFFSET));
        key.setUpdatedAt(key.getLastUsedAt());
        apiKeyMapper.updateById(key);
        return new EnterpriseApiPrincipal(key.getEnterpriseId(), key.getId(), key.getAppKey());
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
