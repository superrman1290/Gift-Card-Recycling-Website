package com.shouka.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.Set;

public final class UserDtos {

    private UserDtos() {
    }

    public record UserProfileResponse(
            Long id,
            String mobile,
            String nickname,
            String status,
            Set<String> roles,
            String identityStatus,
            long paymentAccountCount) {

        public UserProfileResponse {
            roles = Set.copyOf(roles);
        }
    }

    public record IdentitySubmitRequest(
            @NotBlank @Size(min = 2, max = 64, message = "请输入正确的姓名") String realName,
            @NotBlank
            @Pattern(regexp = "^\\d{17}[\\dXx]$", message = "请输入正确的 18 位身份证号")
            String idCardNo,
            @Positive(message = "身份证正面文件编号必须为正数") Long idCardFrontFileId,
            @Positive(message = "身份证背面文件编号必须为正数") Long idCardBackFileId) {
    }

    public record IdentityReviewRequest(
            @NotBlank
            @Pattern(regexp = "^(APPROVED|REJECTED)$", message = "审核结果不正确")
            String result,
            @Size(max = 255, message = "审核备注不能超过 255 个字符")
            String remark) {
    }

    public record IdentityResponse(
            Long id,
            Long userId,
            String mobile,
            String realName,
            String idCardNo,
            String status,
            String rejectReason,
            LocalDateTime submittedAt,
            LocalDateTime reviewedAt) {
    }

    public record SubmissionEligibilityResponse(boolean eligible, String identityStatus) {
    }

    public record PaymentAccountCreateRequest(
            @NotBlank
            @Pattern(regexp = "^(BANK_CARD|ALIPAY|WECHAT)$", message = "收款账户类型不正确")
            String accountType,
            @NotBlank @Size(max = 64, message = "账户姓名不能超过 64 个字符") String accountName,
            @NotBlank @Size(min = 5, max = 128, message = "请输入正确的收款账号") String accountNo) {
    }

    public record PaymentAccountResponse(
            Long id,
            String accountType,
            String accountName,
            String accountNo,
            boolean defaultAccount,
            LocalDateTime createdAt) {
    }
}
