package com.shouka.common.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    BAD_REQUEST(40000, "请求参数不正确", HttpStatus.BAD_REQUEST),
    INVALID_SMS_CODE(40001, "短信验证码不正确或已过期", HttpStatus.BAD_REQUEST),
    ACCOUNT_NAME_MISMATCH(40002, "收款账户姓名必须与实名认证姓名一致", HttpStatus.BAD_REQUEST),
    UNAUTHORIZED(40100, "请先完成身份认证", HttpStatus.UNAUTHORIZED),
    INVALID_CREDENTIALS(40101, "手机号或密码不正确", HttpStatus.UNAUTHORIZED),
    TOKEN_INVALID(40102, "登录凭证无效或已过期", HttpStatus.UNAUTHORIZED),
    FORBIDDEN(40300, "没有权限访问该资源", HttpStatus.FORBIDDEN),
    USER_DISABLED(40301, "用户账号不可用", HttpStatus.FORBIDDEN),
    IDENTITY_REQUIRED(40302, "请先完成并通过实名认证", HttpStatus.FORBIDDEN),
    RESOURCE_NOT_FOUND(40400, "请求的资源不存在", HttpStatus.NOT_FOUND),
    IDENTITY_NOT_FOUND(40401, "实名认证记录不存在", HttpStatus.NOT_FOUND),
    PAYMENT_ACCOUNT_NOT_FOUND(40402, "收款账户不存在", HttpStatus.NOT_FOUND),
    CARD_CATEGORY_NOT_FOUND(40403, "卡券分类不存在", HttpStatus.NOT_FOUND),
    CARD_PRODUCT_NOT_FOUND(40404, "卡种不存在", HttpStatus.NOT_FOUND),
    CARD_DENOMINATION_NOT_FOUND(40405, "卡券面值不存在", HttpStatus.NOT_FOUND),
    RECOVERY_RATE_NOT_FOUND(40406, "回收率配置不存在", HttpStatus.NOT_FOUND),
    QUOTE_NOT_FOUND(40407, "报价不存在", HttpStatus.NOT_FOUND),
    ORDER_NOT_FOUND(40408, "回收订单不存在", HttpStatus.NOT_FOUND),
    SETTLEMENT_NOT_FOUND(40409, "结算单不存在", HttpStatus.NOT_FOUND),
    PAYMENT_REQUEST_NOT_FOUND(40410, "支付请求不存在", HttpStatus.NOT_FOUND),
    INVENTORY_NOT_FOUND(40411, "库存记录不存在", HttpStatus.NOT_FOUND),
    ENTERPRISE_NOT_FOUND(40412, "企业不存在", HttpStatus.NOT_FOUND),
    ENTERPRISE_MEMBER_NOT_FOUND(40413, "企业成员不存在", HttpStatus.NOT_FOUND),
    ENTERPRISE_API_KEY_NOT_FOUND(40414, "API Key 不存在", HttpStatus.NOT_FOUND),
    ENTERPRISE_BATCH_NOT_FOUND(40415, "企业批次不存在", HttpStatus.NOT_FOUND),
    MOBILE_ALREADY_REGISTERED(40901, "该手机号已注册", HttpStatus.CONFLICT),
    IDENTITY_STATUS_CONFLICT(40902, "当前实名认证状态不允许此操作", HttpStatus.CONFLICT),
    DUPLICATE_PAYMENT_ACCOUNT(40903, "该收款账户已存在", HttpStatus.CONFLICT),
    DUPLICATE_CARD_CATEGORY(40904, "卡券分类编码已存在", HttpStatus.CONFLICT),
    DUPLICATE_CARD_PRODUCT(40905, "卡种编码已存在", HttpStatus.CONFLICT),
    DUPLICATE_CARD_DENOMINATION(40906, "该卡种面值已存在", HttpStatus.CONFLICT),
    QUOTE_EXPIRED(40907, "报价已过期，请重新获取", HttpStatus.CONFLICT),
    CARD_PRODUCT_UNAVAILABLE(40908, "卡种或面值暂不可报价", HttpStatus.CONFLICT),
    RECOVERY_RATE_UNAVAILABLE(40909, "当前面值暂未配置可用回收率", HttpStatus.CONFLICT),
    DUPLICATE_CARD_SUBMISSION(40910, "该卡号已提交，请勿重复提交", HttpStatus.CONFLICT),
    IDEMPOTENCY_CONFLICT(40911, "幂等键已用于其他请求", HttpStatus.CONFLICT),
    QUOTE_ALREADY_USED(40912, "该报价已创建订单", HttpStatus.CONFLICT),
    ORDER_STATUS_CONFLICT(40913, "当前订单状态不允许此操作", HttpStatus.CONFLICT),
    ORDER_REQUEST_MISMATCH(40914, "订单内容与报价不一致", HttpStatus.CONFLICT),
    RISK_REVIEW_CONFLICT(40915, "当前风控审核状态不允许此操作", HttpStatus.CONFLICT),
    APPEAL_STATUS_CONFLICT(40916, "当前订单或申诉状态不允许此操作", HttpStatus.CONFLICT),
    VERIFICATION_MESSAGE_MISMATCH(40917, "验卡消息与持久化任务不一致", HttpStatus.CONFLICT),
    SETTLEMENT_STATUS_CONFLICT(40918, "当前订单或结算状态不允许此操作", HttpStatus.CONFLICT),
    PAYMENT_IDEMPOTENCY_CONFLICT(40919, "支付幂等键已用于其他请求", HttpStatus.CONFLICT),
    INVENTORY_STATUS_CONFLICT(40920, "当前库存状态不允许此操作", HttpStatus.CONFLICT),
    ENTERPRISE_STATUS_CONFLICT(40921, "当前企业认证状态不允许此操作", HttpStatus.CONFLICT),
    ENTERPRISE_MEMBER_CONFLICT(40922, "企业成员已存在或状态冲突", HttpStatus.CONFLICT),
    ENTERPRISE_BATCH_CONFLICT(40923, "批次号、幂等键或文件已用于其他请求", HttpStatus.CONFLICT),
    ENTERPRISE_API_KEY_CONFLICT(40924, "API Key 状态不允许此操作", HttpStatus.CONFLICT),
    API_SIGNATURE_INVALID(40103, "开放 API 签名无效", HttpStatus.UNAUTHORIZED),
    API_TIMESTAMP_INVALID(40104, "开放 API 时间戳已过期", HttpStatus.UNAUTHORIZED),
    API_NONCE_REPLAYED(40105, "开放 API Nonce 已使用", HttpStatus.UNAUTHORIZED),
    API_IP_FORBIDDEN(40303, "当前 IP 不在企业白名单", HttpStatus.FORBIDDEN),
    LOGIN_RATE_LIMITED(42901, "登录失败次数过多，请稍后再试", HttpStatus.TOO_MANY_REQUESTS),
    ENTERPRISE_API_RATE_LIMITED(42902, "企业 API 请求过于频繁", HttpStatus.TOO_MANY_REQUESTS),
    VERIFICATION_TASK_PUBLISH_FAILED(50301, "验卡任务发送失败，请使用原幂等键重试", HttpStatus.SERVICE_UNAVAILABLE),
    INTERNAL_ERROR(50000, "系统暂时不可用", HttpStatus.INTERNAL_SERVER_ERROR);

    private final int code;
    private final String message;
    private final HttpStatus httpStatus;

    ErrorCode(int code, String message, HttpStatus httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }

    public int code() {
        return code;
    }

    public String message() {
        return message;
    }

    public HttpStatus httpStatus() {
        return httpStatus;
    }
}
