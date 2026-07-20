package com.shouka.common.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    BAD_REQUEST(40000, "请求参数不正确", HttpStatus.BAD_REQUEST),
    UNAUTHORIZED(40100, "请先完成身份认证", HttpStatus.UNAUTHORIZED),
    FORBIDDEN(40300, "没有权限访问该资源", HttpStatus.FORBIDDEN),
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

