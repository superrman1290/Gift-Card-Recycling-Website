package com.shouka.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shouka.common.encryption.SensitiveDataCipher;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.common.util.Masking;
import com.shouka.user.dto.UserDtos.IdentityResponse;
import com.shouka.user.dto.UserDtos.IdentityReviewRequest;
import com.shouka.user.dto.UserDtos.IdentitySubmitRequest;
import com.shouka.user.dto.UserDtos.SubmissionEligibilityResponse;
import com.shouka.user.mapper.IdentityVerificationMapper;
import com.shouka.user.model.IdentityVerificationEntity;
import com.shouka.user.model.SysUserEntity;
import com.shouka.user.repository.UserRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IdentityApplicationService {

    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);

    private final IdentityVerificationMapper mapper;
    private final UserRepository userRepository;
    private final SensitiveDataCipher cipher;
    private final Clock clock;

    public IdentityApplicationService(
            IdentityVerificationMapper mapper,
            UserRepository userRepository,
            SensitiveDataCipher cipher,
            Clock clock) {
        this.mapper = mapper;
        this.userRepository = userRepository;
        this.cipher = cipher;
        this.clock = clock;
    }

    /** Returns the current user's identity status without exposing the full ID number. */
    public IdentityResponse getForUser(Long userId) {
        return findEntityForUser(userId)
                .map(this::toResponse)
                .orElse(new IdentityResponse(
                        null, userId, null, null, null, "NOT_SUBMITTED", null, null, null));
    }

    /** Creates or resubmits an identity verification request for a rejected user. */
    @Transactional
    public IdentityResponse submit(Long userId, IdentitySubmitRequest request) {
        LocalDateTime now = now();
        String normalizedIdCard = request.idCardNo().trim().toUpperCase(Locale.ROOT);
        IdentityVerificationEntity entity = findEntityForUser(userId).orElse(null);
        if (entity == null) {
            entity = new IdentityVerificationEntity();
            entity.setUserId(userId);
        } else if (!"REJECTED".equals(entity.getStatus())) {
            throw new BusinessException(ErrorCode.IDENTITY_STATUS_CONFLICT);
        }
        entity.setRealName(request.realName().trim());
        entity.setIdCardNoEncrypted(cipher.encrypt(normalizedIdCard));
        entity.setIdCardNoMasked(Masking.idCard(normalizedIdCard));
        entity.setIdCardFrontFileId(request.idCardFrontFileId());
        entity.setIdCardBackFileId(request.idCardBackFileId());
        entity.setStatus("PENDING");
        entity.setRejectReason(null);
        entity.setReviewedBy(null);
        entity.setReviewedAt(null);
        entity.setSubmittedAt(now);
        entity.setUpdatedAt(now);
        if (entity.getId() == null) {
            mapper.insert(entity);
        } else {
            mapper.updateById(entity);
        }
        return toResponse(entity);
    }

    /** Lists identity requests for platform review, returning masked sensitive fields only. */
    public List<IdentityResponse> listForAdmin(String status) {
        if (!List.of("PENDING", "APPROVED", "REJECTED").contains(status)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "实名认证状态不正确");
        }
        return mapper.selectList(new LambdaQueryWrapper<IdentityVerificationEntity>()
                        .eq(IdentityVerificationEntity::getStatus, status)
                        .orderByAsc(IdentityVerificationEntity::getSubmittedAt))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    /** Applies an administrator decision to a pending identity request. */
    @Transactional
    public IdentityResponse review(Long verificationId, Long reviewerId, IdentityReviewRequest request) {
        IdentityVerificationEntity entity = mapper.selectById(verificationId);
        if (entity == null) {
            throw new BusinessException(ErrorCode.IDENTITY_NOT_FOUND);
        }
        if (!"PENDING".equals(entity.getStatus())) {
            throw new BusinessException(ErrorCode.IDENTITY_STATUS_CONFLICT);
        }
        String remark = request.remark() == null ? null : request.remark().trim();
        if ("REJECTED".equals(request.result()) && (remark == null || remark.isBlank())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "拒绝实名认证时必须填写原因");
        }
        entity.setStatus(request.result());
        entity.setRejectReason("REJECTED".equals(request.result()) ? remark : null);
        entity.setReviewedBy(reviewerId);
        entity.setReviewedAt(now());
        entity.setUpdatedAt(now());
        mapper.updateById(entity);
        return toResponse(entity);
    }

    /** Enforces the reusable identity gate required before card submission and payment setup. */
    public IdentityVerificationEntity requireApproved(Long userId) {
        return findEntityForUser(userId)
                .filter(identity -> "APPROVED".equals(identity.getStatus()))
                .orElseThrow(() -> new BusinessException(ErrorCode.IDENTITY_REQUIRED));
    }

    /** Returns card-submission eligibility while preserving the same domain gate used by later stages. */
    public SubmissionEligibilityResponse submissionEligibility(Long userId) {
        IdentityVerificationEntity identity = requireApproved(userId);
        return new SubmissionEligibilityResponse(true, identity.getStatus());
    }

    /** Returns the current identity status for profile summaries. */
    public String statusForUser(Long userId) {
        return findEntityForUser(userId).map(IdentityVerificationEntity::getStatus).orElse("NOT_SUBMITTED");
    }

    private java.util.Optional<IdentityVerificationEntity> findEntityForUser(Long userId) {
        return java.util.Optional.ofNullable(mapper.selectOne(new LambdaQueryWrapper<IdentityVerificationEntity>()
                .eq(IdentityVerificationEntity::getUserId, userId)));
    }

    private IdentityResponse toResponse(IdentityVerificationEntity entity) {
        SysUserEntity user = userRepository.findById(entity.getUserId()).orElse(null);
        return new IdentityResponse(
                entity.getId(),
                entity.getUserId(),
                user == null ? null : Masking.mobile(user.getMobile()),
                entity.getRealName(),
                entity.getIdCardNoMasked(),
                entity.getStatus(),
                entity.getRejectReason(),
                entity.getSubmittedAt(),
                entity.getReviewedAt());
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), BUSINESS_ZONE_OFFSET);
    }
}
