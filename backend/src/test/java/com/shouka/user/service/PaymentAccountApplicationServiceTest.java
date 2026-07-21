package com.shouka.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shouka.common.encryption.SensitiveDataCipher;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.common.util.Hashes;
import com.shouka.user.dto.UserDtos.PaymentAccountCreateRequest;
import com.shouka.user.mapper.PaymentAccountMapper;
import com.shouka.user.model.IdentityVerificationEntity;
import com.shouka.user.model.PaymentAccountEntity;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentAccountApplicationServiceTest {

    @Mock
    private PaymentAccountMapper mapper;
    @Mock
    private IdentityApplicationService identityService;
    @Mock
    private SensitiveDataCipher cipher;

    private PaymentAccountApplicationService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-07-20T07:00:00Z"), ZoneOffset.UTC);
        service = new PaymentAccountApplicationService(mapper, identityService, cipher, clock);
    }

    @Test
    void createEncryptsAccountAndMakesFirstAccountDefault() {
        when(identityService.requireApproved(7L)).thenReturn(approvedIdentity("张三"));
        when(mapper.selectCount(any())).thenReturn(0L);
        when(cipher.encrypt("user@example.com")).thenReturn("v1:encrypted-account");

        var response = service.create(
                7L,
                new PaymentAccountCreateRequest("ALIPAY", " 张三 ", " user@example.com "));

        ArgumentCaptor<PaymentAccountEntity> entityCaptor = ArgumentCaptor.forClass(PaymentAccountEntity.class);
        verify(mapper).insert(entityCaptor.capture());
        PaymentAccountEntity entity = entityCaptor.getValue();
        assertThat(entity.getAccountNoEncrypted()).isEqualTo("v1:encrypted-account");
        assertThat(entity.getAccountNoHash()).isEqualTo(Hashes.sha256("user@example.com"));
        assertThat(entity.getAccountNoMasked()).isEqualTo("use*********.com");
        assertThat(entity.getIsDefault()).isEqualTo(1);
        assertThat(response.accountNo()).isEqualTo("use*********.com");
        assertThat(response.defaultAccount()).isTrue();
    }

    @Test
    void createRejectsAccountNameThatDiffersFromApprovedIdentity() {
        when(identityService.requireApproved(7L)).thenReturn(approvedIdentity("张三"));

        assertThatThrownBy(() -> service.create(
                        7L,
                        new PaymentAccountCreateRequest("ALIPAY", "李四", "user@example.com")))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_NAME_MISMATCH));

        verify(mapper, never()).insert(any(PaymentAccountEntity.class));
        verify(cipher, never()).encrypt(any());
    }

    private IdentityVerificationEntity approvedIdentity(String realName) {
        IdentityVerificationEntity identity = new IdentityVerificationEntity();
        identity.setUserId(7L);
        identity.setRealName(realName);
        identity.setStatus("APPROVED");
        return identity;
    }
}
