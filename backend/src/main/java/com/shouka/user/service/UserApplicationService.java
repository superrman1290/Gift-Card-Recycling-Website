package com.shouka.user.service;

import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.common.util.Masking;
import com.shouka.user.dto.UserDtos.UserProfileResponse;
import com.shouka.user.model.SysUserEntity;
import com.shouka.user.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class UserApplicationService {

    private final UserRepository userRepository;
    private final IdentityApplicationService identityService;
    private final PaymentAccountApplicationService paymentAccountService;

    public UserApplicationService(
            UserRepository userRepository,
            IdentityApplicationService identityService,
            PaymentAccountApplicationService paymentAccountService) {
        this.userRepository = userRepository;
        this.identityService = identityService;
        this.paymentAccountService = paymentAccountService;
    }

    /** Returns the authenticated user's profile summary and stage-two readiness state. */
    public UserProfileResponse getProfile(Long userId) {
        SysUserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
        return new UserProfileResponse(
                user.getId(),
                Masking.mobile(user.getMobile()),
                user.getNickname(),
                user.getStatus(),
                userRepository.findRoleCodes(userId),
                identityService.statusForUser(userId),
                paymentAccountService.count(userId));
    }
}
