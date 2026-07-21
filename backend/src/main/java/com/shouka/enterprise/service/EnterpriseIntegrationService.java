package com.shouka.enterprise.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shouka.common.encryption.SensitiveDataCipher;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.common.response.PageResponse;
import com.shouka.enterprise.dto.EnterpriseDtos.ApiKeyCreatedResponse;
import com.shouka.enterprise.dto.EnterpriseDtos.ApiKeyResponse;
import com.shouka.enterprise.dto.EnterpriseDtos.ApiRequestLogResponse;
import com.shouka.enterprise.dto.EnterpriseDtos.EnterpriseSettlementResponse;
import com.shouka.enterprise.dto.EnterpriseDtos.IpWhitelistCreateRequest;
import com.shouka.enterprise.dto.EnterpriseDtos.IpWhitelistResponse;
import com.shouka.enterprise.mapper.ApiRequestLogMapper;
import com.shouka.enterprise.mapper.EnterpriseApiKeyMapper;
import com.shouka.enterprise.mapper.EnterpriseBatchMapper;
import com.shouka.enterprise.mapper.EnterpriseIpWhitelistMapper;
import com.shouka.enterprise.mapper.EnterpriseSettlementMapper;
import com.shouka.enterprise.model.ApiRequestLogEntity;
import com.shouka.enterprise.model.EnterpriseApiKeyEntity;
import com.shouka.enterprise.model.EnterpriseBatchEntity;
import com.shouka.enterprise.model.EnterpriseIpWhitelistEntity;
import com.shouka.enterprise.model.EnterpriseSettlementEntity;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EnterpriseIntegrationService {
    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);
    private final EnterpriseApiKeyMapper apiKeyMapper;
    private final EnterpriseIpWhitelistMapper ipMapper;
    private final ApiRequestLogMapper logMapper;
    private final EnterpriseSettlementMapper settlementMapper;
    private final EnterpriseBatchMapper batchMapper;
    private final EnterpriseAccessService accessService;
    private final SensitiveDataCipher cipher;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public EnterpriseIntegrationService(
            EnterpriseApiKeyMapper apiKeyMapper, EnterpriseIpWhitelistMapper ipMapper,
            ApiRequestLogMapper logMapper, EnterpriseSettlementMapper settlementMapper,
            EnterpriseBatchMapper batchMapper, EnterpriseAccessService accessService,
            SensitiveDataCipher cipher, Clock clock) {
        this.apiKeyMapper = apiKeyMapper;
        this.ipMapper = ipMapper;
        this.logMapper = logMapper;
        this.settlementMapper = settlementMapper;
        this.batchMapper = batchMapper;
        this.accessService = accessService;
        this.cipher = cipher;
        this.clock = clock;
    }

    public List<ApiKeyResponse> listKeys(Long userId) {
        Long enterpriseId = accessService.requireAdmin(userId).enterprise().getId();
        return apiKeyMapper.selectList(new LambdaQueryWrapper<EnterpriseApiKeyEntity>()
                        .eq(EnterpriseApiKeyEntity::getEnterpriseId, enterpriseId)
                        .orderByDesc(EnterpriseApiKeyEntity::getId))
                .stream().map(this::toKey).toList();
    }

    @Transactional
    public ApiKeyCreatedResponse createKey(Long userId, String name) {
        Long enterpriseId = accessService.requireApprovedAdmin(userId).enterprise().getId();
        String appKey = "ska_" + token(18);
        String secret = "sks_" + token(32);
        LocalDateTime now = now();
        EnterpriseApiKeyEntity key = new EnterpriseApiKeyEntity();
        key.setEnterpriseId(enterpriseId);
        key.setName(name.trim());
        key.setAppKey(appKey);
        key.setSecretEncrypted(cipher.encrypt(secret));
        key.setSecretMasked(secret.substring(0, 8) + "********************************");
        key.setStatus("ACTIVE");
        key.setCreatedBy(userId);
        key.setUpdatedAt(now);
        apiKeyMapper.insert(key);
        return new ApiKeyCreatedResponse(toKey(key), secret);
    }

    @Transactional
    public ApiKeyResponse revokeKey(Long userId, Long keyId) {
        Long enterpriseId = accessService.requireApprovedAdmin(userId).enterprise().getId();
        EnterpriseApiKeyEntity key = apiKeyMapper.selectById(keyId);
        if (key == null || !enterpriseId.equals(key.getEnterpriseId())) {
            throw new BusinessException(ErrorCode.ENTERPRISE_API_KEY_NOT_FOUND);
        }
        if (!"ACTIVE".equals(key.getStatus())) {
            throw new BusinessException(ErrorCode.ENTERPRISE_API_KEY_CONFLICT);
        }
        key.setStatus("REVOKED");
        key.setUpdatedAt(now());
        apiKeyMapper.updateById(key);
        return toKey(key);
    }

    public List<IpWhitelistResponse> listIps(Long userId) {
        Long enterpriseId = accessService.requireAdmin(userId).enterprise().getId();
        return ipMapper.selectList(new LambdaQueryWrapper<EnterpriseIpWhitelistEntity>()
                        .eq(EnterpriseIpWhitelistEntity::getEnterpriseId, enterpriseId)
                        .orderByAsc(EnterpriseIpWhitelistEntity::getId))
                .stream().map(this::toIp).toList();
    }

    @Transactional
    public IpWhitelistResponse addIp(Long userId, IpWhitelistCreateRequest request) {
        Long enterpriseId = accessService.requireApprovedAdmin(userId).enterprise().getId();
        EnterpriseIpWhitelistEntity item = new EnterpriseIpWhitelistEntity();
        item.setEnterpriseId(enterpriseId);
        item.setIpAddress(request.ipAddress().trim());
        item.setRemark(request.remark() == null ? null : request.remark().trim());
        item.setCreatedBy(userId);
        try {
            ipMapper.insert(item);
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(ErrorCode.ENTERPRISE_API_KEY_CONFLICT, "该 IP 已在白名单中");
        }
        return toIp(item);
    }

    @Transactional
    public void deleteIp(Long userId, Long itemId) {
        Long enterpriseId = accessService.requireApprovedAdmin(userId).enterprise().getId();
        EnterpriseIpWhitelistEntity item = ipMapper.selectById(itemId);
        if (item == null || !enterpriseId.equals(item.getEnterpriseId())) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        ipMapper.deleteById(itemId);
    }

    public PageResponse<ApiRequestLogResponse> logs(Long userId, long page, long pageSize) {
        Long enterpriseId = accessService.requireMember(userId).enterprise().getId();
        Page<ApiRequestLogEntity> result = logMapper.selectPage(Page.of(page, pageSize),
                new LambdaQueryWrapper<ApiRequestLogEntity>()
                        .eq(ApiRequestLogEntity::getEnterpriseId, enterpriseId)
                        .orderByDesc(ApiRequestLogEntity::getCreatedAt));
        return new PageResponse<>(result.getRecords().stream().map(this::toLog).toList(),
                result.getCurrent(), result.getSize(), result.getTotal());
    }

    public PageResponse<EnterpriseSettlementResponse> settlements(Long userId, long page, long pageSize) {
        Long enterpriseId = accessService.requireMember(userId).enterprise().getId();
        Page<EnterpriseSettlementEntity> result = settlementMapper.selectPage(Page.of(page, pageSize),
                new LambdaQueryWrapper<EnterpriseSettlementEntity>()
                        .eq(EnterpriseSettlementEntity::getEnterpriseId, enterpriseId)
                        .orderByDesc(EnterpriseSettlementEntity::getCreatedAt));
        return new PageResponse<>(result.getRecords().stream().map(item -> {
            EnterpriseBatchEntity batch = batchMapper.selectById(item.getBatchId());
            return new EnterpriseSettlementResponse(item.getId(), item.getBatchId(),
                    batch == null ? null : batch.getBatchNo(), item.getSettlementNo(),
                    item.getAmount(), item.getStatus(), item.getCreatedAt());
        }).toList(), result.getCurrent(), result.getSize(), result.getTotal());
    }

    public EnterpriseApiKeyEntity findKey(String appKey) {
        return apiKeyMapper.selectOne(new LambdaQueryWrapper<EnterpriseApiKeyEntity>()
                .eq(EnterpriseApiKeyEntity::getAppKey, appKey));
    }

    private ApiKeyResponse toKey(EnterpriseApiKeyEntity key) {
        return new ApiKeyResponse(key.getId(), key.getName(), key.getAppKey(), key.getSecretMasked(),
                key.getStatus(), key.getLastUsedAt(), key.getCreatedAt());
    }

    private IpWhitelistResponse toIp(EnterpriseIpWhitelistEntity item) {
        return new IpWhitelistResponse(item.getId(), item.getIpAddress(), item.getRemark(), item.getCreatedAt());
    }

    private ApiRequestLogResponse toLog(ApiRequestLogEntity item) {
        return new ApiRequestLogResponse(item.getId(), item.getAppKey(), item.getRequestMethod(),
                item.getRequestPath(), item.getRequestIp(), item.getRequestId(), item.getResponseStatus(),
                item.getResultCode(), item.getDurationMs(), item.getCreatedAt());
    }

    private String token(int bytes) {
        byte[] value = new byte[bytes];
        random.nextBytes(value);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), BUSINESS_ZONE_OFFSET);
    }
}
