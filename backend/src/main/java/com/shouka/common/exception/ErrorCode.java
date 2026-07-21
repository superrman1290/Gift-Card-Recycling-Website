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
    MOBILE_ALREADY_REGISTERED(40901, "该手机号已注册", HttpStatus.CONFLICT),
    IDENTITY_STATUS_CONFLICT(40902, "当前实名认证状态不允许此操作", HttpStatus.CONFLICT),
    DUPLICATE_PAYMENT_ACCOUNT(40903, "该收款账户已存在", HttpStatus.CONFLICT),
    LOGIN_RATE_LIMITED(42901, "登录失败次数过多，请稍后再试", HttpStatus.TOO_MANY_REQUESTS),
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
