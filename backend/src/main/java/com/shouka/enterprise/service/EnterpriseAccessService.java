package com.shouka.enterprise.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.enterprise.mapper.EnterpriseMapper;
import com.shouka.enterprise.mapper.EnterpriseMemberMapper;
import com.shouka.enterprise.model.EnterpriseEntity;
import com.shouka.enterprise.model.EnterpriseMemberEntity;
import org.springframework.stereotype.Service;

@Service
public class EnterpriseAccessService {
    private final EnterpriseMapper enterpriseMapper;
    private final EnterpriseMemberMapper memberMapper;

    public EnterpriseAccessService(EnterpriseMapper enterpriseMapper, EnterpriseMemberMapper memberMapper) {
        this.enterpriseMapper = enterpriseMapper;
        this.memberMapper = memberMapper;
    }

    public EnterpriseContext requireMember(Long userId) {
        EnterpriseMemberEntity member = memberMapper.selectOne(
                new LambdaQueryWrapper<EnterpriseMemberEntity>()
                        .eq(EnterpriseMemberEntity::getUserId, userId)
                        .eq(EnterpriseMemberEntity::getStatus, "ACTIVE"));
        if (member == null) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        EnterpriseEntity enterprise = enterpriseMapper.selectById(member.getEnterpriseId());
        if (enterprise == null) {
            throw new BusinessException(ErrorCode.ENTERPRISE_NOT_FOUND);
        }
        return new EnterpriseContext(enterprise, member);
    }

    public EnterpriseContext requireAdmin(Long userId) {
        EnterpriseContext context = requireMember(userId);
        if (!"ENTERPRISE_ADMIN".equals(context.member().getRoleCode())) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return context;
    }

    public EnterpriseContext requireApprovedMember(Long userId) {
        EnterpriseContext context = requireMember(userId);
        requireApproved(context.enterprise());
        return context;
    }

    public EnterpriseContext requireApprovedAdmin(Long userId) {
        EnterpriseContext context = requireAdmin(userId);
        requireApproved(context.enterprise());
        return context;
    }

    public EnterpriseEntity requireApproved(Long enterpriseId) {
        EnterpriseEntity enterprise = enterpriseMapper.selectById(enterpriseId);
        if (enterprise == null) {
            throw new BusinessException(ErrorCode.ENTERPRISE_NOT_FOUND);
        }
        requireApproved(enterprise);
        return enterprise;
    }

    private void requireApproved(EnterpriseEntity enterprise) {
        if (!"APPROVED".equals(enterprise.getStatus())) {
            throw new BusinessException(ErrorCode.ENTERPRISE_STATUS_CONFLICT, "企业认证通过后方可使用该功能");
        }
    }

    public record EnterpriseContext(EnterpriseEntity enterprise, EnterpriseMemberEntity member) { }
}
