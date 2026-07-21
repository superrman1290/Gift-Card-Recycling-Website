package com.shouka.enterprise.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.common.response.PageResponse;
import com.shouka.enterprise.dto.EnterpriseDtos.EnterpriseOverviewResponse;
import com.shouka.enterprise.dto.EnterpriseDtos.EnterpriseProfileResponse;
import com.shouka.enterprise.dto.EnterpriseDtos.EnterpriseReviewRequest;
import com.shouka.enterprise.dto.EnterpriseDtos.MemberCreateRequest;
import com.shouka.enterprise.dto.EnterpriseDtos.MemberResponse;
import com.shouka.enterprise.mapper.EnterpriseApiKeyMapper;
import com.shouka.enterprise.mapper.EnterpriseBatchMapper;
import com.shouka.enterprise.mapper.EnterpriseMapper;
import com.shouka.enterprise.mapper.EnterpriseMemberMapper;
import com.shouka.enterprise.mapper.EnterpriseSettlementMapper;
import com.shouka.enterprise.model.EnterpriseApiKeyEntity;
import com.shouka.enterprise.model.EnterpriseBatchEntity;
import com.shouka.enterprise.model.EnterpriseEntity;
import com.shouka.enterprise.model.EnterpriseMemberEntity;
import com.shouka.enterprise.model.EnterpriseSettlementEntity;
import com.shouka.user.model.SysUserEntity;
import com.shouka.user.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EnterpriseManagementService {
    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);
    private final EnterpriseMapper enterpriseMapper;
    private final EnterpriseMemberMapper memberMapper;
    private final EnterpriseBatchMapper batchMapper;
    private final EnterpriseApiKeyMapper apiKeyMapper;
    private final EnterpriseSettlementMapper settlementMapper;
    private final UserRepository userRepository;
    private final EnterpriseAccessService accessService;
    private final Clock clock;

    public EnterpriseManagementService(
            EnterpriseMapper enterpriseMapper, EnterpriseMemberMapper memberMapper,
            EnterpriseBatchMapper batchMapper, EnterpriseApiKeyMapper apiKeyMapper,
            EnterpriseSettlementMapper settlementMapper, UserRepository userRepository,
            EnterpriseAccessService accessService, Clock clock) {
        this.enterpriseMapper = enterpriseMapper;
        this.memberMapper = memberMapper;
        this.batchMapper = batchMapper;
        this.apiKeyMapper = apiKeyMapper;
        this.settlementMapper = settlementMapper;
        this.userRepository = userRepository;
        this.accessService = accessService;
        this.clock = clock;
    }

    public EnterpriseOverviewResponse overview(Long userId) {
        EnterpriseAccessService.EnterpriseContext context = accessService.requireMember(userId);
        Long enterpriseId = context.enterprise().getId();
        long memberCount = memberMapper.selectCount(new LambdaQueryWrapper<EnterpriseMemberEntity>()
                .eq(EnterpriseMemberEntity::getEnterpriseId, enterpriseId)
                .eq(EnterpriseMemberEntity::getStatus, "ACTIVE"));
        long batchCount = batchMapper.selectCount(new LambdaQueryWrapper<EnterpriseBatchEntity>()
                .eq(EnterpriseBatchEntity::getEnterpriseId, enterpriseId));
        long keyCount = apiKeyMapper.selectCount(new LambdaQueryWrapper<EnterpriseApiKeyEntity>()
                .eq(EnterpriseApiKeyEntity::getEnterpriseId, enterpriseId)
                .eq(EnterpriseApiKeyEntity::getStatus, "ACTIVE"));
        BigDecimal pending = settlementMapper.selectList(new LambdaQueryWrapper<EnterpriseSettlementEntity>()
                        .eq(EnterpriseSettlementEntity::getEnterpriseId, enterpriseId)
                        .eq(EnterpriseSettlementEntity::getStatus, "PENDING"))
                .stream().map(EnterpriseSettlementEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new EnterpriseOverviewResponse(toProfile(context.enterprise(), context.member()),
                memberCount, batchCount, keyCount, pending);
    }

    public EnterpriseProfileResponse profile(Long userId) {
        EnterpriseAccessService.EnterpriseContext context = accessService.requireMember(userId);
        return toProfile(context.enterprise(), context.member());
    }

    public List<MemberResponse> members(Long userId) {
        Long enterpriseId = accessService.requireAdmin(userId).enterprise().getId();
        return memberMapper.selectList(new LambdaQueryWrapper<EnterpriseMemberEntity>()
                        .eq(EnterpriseMemberEntity::getEnterpriseId, enterpriseId)
                        .orderByAsc(EnterpriseMemberEntity::getId))
                .stream().map(this::toMember).toList();
    }

    @Transactional
    public MemberResponse addMember(Long userId, MemberCreateRequest request) {
        EnterpriseAccessService.EnterpriseContext context = accessService.requireApprovedAdmin(userId);
        SysUserEntity target = userRepository.findByMobile(request.mobile())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "成员手机号尚未注册"));
        EnterpriseMemberEntity member = new EnterpriseMemberEntity();
        member.setEnterpriseId(context.enterprise().getId());
        member.setUserId(target.getId());
        member.setRoleCode(request.roleCode());
        member.setStatus("ACTIVE");
        member.setCreatedBy(userId);
        member.setUpdatedAt(now());
        try {
            memberMapper.insert(member);
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(ErrorCode.ENTERPRISE_MEMBER_CONFLICT);
        }
        userRepository.assignRole(target.getId(), request.roleCode());
        return toMember(member);
    }

    @Transactional
    public MemberResponse updateMemberStatus(Long userId, Long memberId, String status) {
        EnterpriseAccessService.EnterpriseContext context = accessService.requireApprovedAdmin(userId);
        EnterpriseMemberEntity member = memberMapper.selectById(memberId);
        if (member == null || !context.enterprise().getId().equals(member.getEnterpriseId())) {
            throw new BusinessException(ErrorCode.ENTERPRISE_MEMBER_NOT_FOUND);
        }
        if (member.getUserId().equals(userId) && "DISABLED".equals(status)) {
            throw new BusinessException(ErrorCode.ENTERPRISE_MEMBER_CONFLICT, "不能停用当前企业管理员");
        }
        member.setStatus(status);
        member.setUpdatedAt(now());
        memberMapper.updateById(member);
        return toMember(member);
    }

    public PageResponse<EnterpriseProfileResponse> listForAdmin(String status, long page, long pageSize) {
        Page<EnterpriseEntity> result = enterpriseMapper.selectPage(Page.of(page, pageSize),
                new LambdaQueryWrapper<EnterpriseEntity>()
                        .eq(status != null && !status.isBlank(), EnterpriseEntity::getStatus, status)
                        .orderByDesc(EnterpriseEntity::getSubmittedAt));
        return new PageResponse<>(result.getRecords().stream()
                .map(item -> toProfile(item, null)).toList(), result.getCurrent(), result.getSize(), result.getTotal());
    }

    @Transactional
    public EnterpriseProfileResponse review(Long adminId, Long enterpriseId, EnterpriseReviewRequest request) {
        EnterpriseEntity enterprise = enterpriseMapper.selectById(enterpriseId);
        if (enterprise == null) {
            throw new BusinessException(ErrorCode.ENTERPRISE_NOT_FOUND);
        }
        if (!"PENDING".equals(enterprise.getStatus()) && !"REJECTED".equals(enterprise.getStatus())) {
            throw new BusinessException(ErrorCode.ENTERPRISE_STATUS_CONFLICT);
        }
        enterprise.setStatus(request.decision());
        enterprise.setRejectReason("REJECTED".equals(request.decision()) ? request.reason() : null);
        enterprise.setReviewedBy(adminId);
        enterprise.setReviewedAt(now());
        enterprise.setUpdatedAt(now());
        enterpriseMapper.updateById(enterprise);
        return toProfile(enterprise, null);
    }

    private EnterpriseProfileResponse toProfile(EnterpriseEntity enterprise, EnterpriseMemberEntity member) {
        return new EnterpriseProfileResponse(
                enterprise.getId(), enterprise.getEnterpriseNo(), enterprise.getName(),
                enterprise.getUnifiedSocialCreditCode(), enterprise.getContactName(),
                enterprise.getContactMobile(), enterprise.getStatus(), enterprise.getRejectReason(),
                enterprise.getSubmittedAt(), enterprise.getReviewedAt(),
                member == null ? null : member.getRoleCode());
    }

    private MemberResponse toMember(EnterpriseMemberEntity member) {
        SysUserEntity user = userRepository.findById(member.getUserId()).orElse(null);
        return new MemberResponse(member.getId(), member.getUserId(),
                user == null ? null : user.getMobile(), user == null ? null : user.getNickname(),
                member.getRoleCode(), member.getStatus(), member.getCreatedAt());
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), BUSINESS_ZONE_OFFSET);
    }
}
