package com.shouka.enterprise.service;

import com.shouka.enterprise.dto.EnterpriseDtos.EnterpriseRegisterRequest;
import com.shouka.enterprise.mapper.EnterpriseMapper;
import com.shouka.enterprise.mapper.EnterpriseMemberMapper;
import com.shouka.enterprise.model.EnterpriseEntity;
import com.shouka.enterprise.model.EnterpriseMemberEntity;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class EnterpriseProvisioningService {
    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);
    private static final DateTimeFormatter NO_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private final EnterpriseMapper enterpriseMapper;
    private final EnterpriseMemberMapper memberMapper;
    private final Clock clock;

    public EnterpriseProvisioningService(
            EnterpriseMapper enterpriseMapper, EnterpriseMemberMapper memberMapper, Clock clock) {
        this.enterpriseMapper = enterpriseMapper;
        this.memberMapper = memberMapper;
        this.clock = clock;
    }

    public EnterpriseEntity createPending(Long userId, EnterpriseRegisterRequest request) {
        LocalDateTime now = now();
        EnterpriseEntity enterprise = new EnterpriseEntity();
        enterprise.setEnterpriseNo("ENT" + NO_TIME.format(now)
                + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT));
        enterprise.setName(request.enterpriseName().trim());
        enterprise.setUnifiedSocialCreditCode(request.unifiedSocialCreditCode().trim().toUpperCase(Locale.ROOT));
        enterprise.setContactName(request.contactName().trim());
        enterprise.setContactMobile(request.mobile());
        enterprise.setStatus("PENDING");
        enterprise.setSubmittedAt(now);
        enterprise.setUpdatedAt(now);
        enterpriseMapper.insert(enterprise);

        EnterpriseMemberEntity member = new EnterpriseMemberEntity();
        member.setEnterpriseId(enterprise.getId());
        member.setUserId(userId);
        member.setRoleCode("ENTERPRISE_ADMIN");
        member.setStatus("ACTIVE");
        member.setCreatedBy(userId);
        member.setUpdatedAt(now);
        memberMapper.insert(member);
        return enterprise;
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), BUSINESS_ZONE_OFFSET);
    }
}
