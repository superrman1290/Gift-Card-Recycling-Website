package com.shouka.recoveryorder.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.shouka.recoveryorder.dto.RecoveryOrderDtos.CardSubmissionRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class RecoveryOrderDtosValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void rejectsControlCharactersInCardCredentials() {
        CardSubmissionRequest request = new CardSubmissionRequest(
                "ABC\u0000DEF", "AB\u0000CD", new BigDecimal("100.00"));

        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactlyInAnyOrder("cardNo", "cardPassword");
    }
}
