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
import com.shouka.user.dto.UserDtos.IdentityReviewRequest;
import com.shouka.user.dto.UserDtos.IdentitySubmitRequest;
import com.shouka.user.mapper.IdentityVerificationMapper;
import com.shouka.user.model.IdentityVerificationEntity;
import com.shouka.user.model.SysUserEntity;
import com.shouka.user.repository.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class IdentityApplicationServiceTest {

    @Mock
    private IdentityVerificationMapper mapper;
    @Mock
    private UserRepository userRepository;
    @Mock
    private SensitiveDataCipher cipher;

    private IdentityApplicationService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-07-20T07:00:00Z"), ZoneOffset.UTC);
        service = new IdentityApplicationService(mapper, userRepository, cipher, clock);
    }

    @Test
    void submitEncryptsIdCardAndReturnsOnlyMaskedValue() {
        when(mapper.selectOne(any())).thenReturn(null);
        when(cipher.encrypt("44010119900101123X")).thenReturn("v1:encrypted-id-card");
        when(userRepository.findById(7L)).thenReturn(Optional.of(user(7L)));

        var response = service.submit(
                7L,
                new IdentitySubmitRequest(" 张三 ", "44010119900101123x", 101L, 102L));

        ArgumentCaptor<IdentityVerificationEntity> entityCaptor =
                ArgumentCaptor.forClass(IdentityVerificationEntity.class);
        verify(mapper).insert(entityCaptor.capture());
        IdentityVerificationEntity entity = entityCaptor.getValue();
        assertThat(entity.getRealName()).isEqualTo("张三");
        assertThat(entity.getIdCardNoEncrypted()).isEqualTo("v1:encrypted-id-card");
        assertThat(entity.getIdCardNoMasked()).isEqualTo("440***********123X");
        assertThat(entity.getStatus()).isEqualTo("PENDING");
        assertThat(response.idCardNo()).isEqualTo("440***********123X");
        assertThat(response.mobile()).isEqualTo("138****8000");
    }

    @Test
    void reviewRequiresReasonWhenRejectingIdentity() {
        IdentityVerificationEntity pending = new IdentityVerificationEntity();
        pending.setId(3L);
        pending.setStatus("PENDING");
        when(mapper.selectById(3L)).thenReturn(pending);

        assertThatThrownBy(() -> service.review(3L, 99L, new IdentityReviewRequest("REJECTED", " ")))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST));

        verify(mapper, never()).updateById(any(IdentityVerificationEntity.class));
    }

    private SysUserEntity user(Long id) {
        SysUserEntity user = new SysUserEntity();
        user.setId(id);
        user.setMobile("13800138000");
        return user;
    }
}
