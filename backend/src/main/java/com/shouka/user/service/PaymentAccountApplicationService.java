package com.shouka.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.shouka.common.encryption.SensitiveDataCipher;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.common.util.Hashes;
import com.shouka.common.util.Masking;
import com.shouka.user.dto.UserDtos.PaymentAccountCreateRequest;
import com.shouka.user.dto.UserDtos.PaymentAccountResponse;
import com.shouka.user.mapper.PaymentAccountMapper;
import com.shouka.user.model.IdentityVerificationEntity;
import com.shouka.user.model.PaymentAccountEntity;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentAccountApplicationService {

    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);

    private final PaymentAccountMapper mapper;
    private final IdentityApplicationService identityService;
    private final SensitiveDataCipher cipher;
    private final Clock clock;

    public PaymentAccountApplicationService(
            PaymentAccountMapper mapper,
            IdentityApplicationService identityService,
            SensitiveDataCipher cipher,
            Clock clock) {
        this.mapper = mapper;
        this.identityService = identityService;
        this.cipher = cipher;
        this.clock = clock;
    }

    /** Lists the current user's active payment accounts with masked account numbers. */
    public List<PaymentAccountResponse> list(Long userId) {
        return mapper.selectList(new LambdaQueryWrapper<PaymentAccountEntity>()
                        .eq(PaymentAccountEntity::getUserId, userId)
                        .orderByDesc(PaymentAccountEntity::getIsDefault)
                        .orderByDesc(PaymentAccountEntity::getCreatedAt))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    /** Adds an encrypted payment account after validating approved identity ownership. */
    @Transactional
    public PaymentAccountResponse create(Long userId, PaymentAccountCreateRequest request) {
        IdentityVerificationEntity identity = identityService.requireApproved(userId);
        String accountName = request.accountName().trim();
        if (!identity.getRealName().equals(accountName)) {
            throw new BusinessException(ErrorCode.ACCOUNT_NAME_MISMATCH);
        }
        String accountNo = request.accountNo().replace(" ", "").trim();
        String accountHash = Hashes.sha256(accountNo);
        Long duplicateCount = mapper.selectCount(new LambdaQueryWrapper<PaymentAccountEntity>()
                .eq(PaymentAccountEntity::getUserId, userId)
                .eq(PaymentAccountEntity::getAccountNoHash, accountHash));
        if (duplicateCount > 0) {
            throw new BusinessException(ErrorCode.DUPLICATE_PAYMENT_ACCOUNT);
        }
        boolean firstAccount = count(userId) == 0;
        PaymentAccountEntity entity = new PaymentAccountEntity();
        entity.setUserId(userId);
        entity.setAccountType(request.accountType());
        entity.setAccountName(accountName);
        entity.setAccountNoEncrypted(cipher.encrypt(accountNo));
        entity.setAccountNoHash(accountHash);
        entity.setAccountNoMasked(Masking.account(accountNo));
        entity.setIsDefault(firstAccount ? 1 : 0);
        entity.setUpdatedAt(now());
        mapper.insert(entity);
        return toResponse(entity);
    }

    /** Makes one owned payment account the default account transactionally. */
    @Transactional
    public PaymentAccountResponse setDefault(Long userId, Long accountId) {
        PaymentAccountEntity account = requireOwned(userId, accountId);
        mapper.update(null, new LambdaUpdateWrapper<PaymentAccountEntity>()
                .eq(PaymentAccountEntity::getUserId, userId)
                .set(PaymentAccountEntity::getIsDefault, 0)
                .set(PaymentAccountEntity::getUpdatedAt, now()));
        account.setIsDefault(1);
        account.setUpdatedAt(now());
        mapper.updateById(account);
        return toResponse(account);
    }

    /** Soft-deletes an owned payment account and promotes another account when necessary. */
    @Transactional
    public void delete(Long userId, Long accountId) {
        PaymentAccountEntity account = requireOwned(userId, accountId);
        mapper.deleteById(account.getId());
        if (Integer.valueOf(1).equals(account.getIsDefault())) {
            List<PaymentAccountEntity> remaining = mapper.selectList(new LambdaQueryWrapper<PaymentAccountEntity>()
                    .eq(PaymentAccountEntity::getUserId, userId)
                    .orderByAsc(PaymentAccountEntity::getCreatedAt));
            if (!remaining.isEmpty()) {
                PaymentAccountEntity replacement = remaining.get(0);
                replacement.setIsDefault(1);
                replacement.setUpdatedAt(now());
                mapper.updateById(replacement);
            }
        }
    }

    /** Counts active payment accounts for the authenticated user's profile summary. */
    public long count(Long userId) {
        return mapper.selectCount(new LambdaQueryWrapper<PaymentAccountEntity>()
                .eq(PaymentAccountEntity::getUserId, userId));
    }

    private PaymentAccountEntity requireOwned(Long userId, Long accountId) {
        PaymentAccountEntity account = mapper.selectOne(new LambdaQueryWrapper<PaymentAccountEntity>()
                .eq(PaymentAccountEntity::getId, accountId)
                .eq(PaymentAccountEntity::getUserId, userId));
        if (account == null) {
            throw new BusinessException(ErrorCode.PAYMENT_ACCOUNT_NOT_FOUND);
        }
        return account;
    }

    private PaymentAccountResponse toResponse(PaymentAccountEntity entity) {
        return new PaymentAccountResponse(
                entity.getId(),
                entity.getAccountType(),
                entity.getAccountName(),
                entity.getAccountNoMasked(),
                Integer.valueOf(1).equals(entity.getIsDefault()),
                entity.getCreatedAt());
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), BUSINESS_ZONE_OFFSET);
    }
}
