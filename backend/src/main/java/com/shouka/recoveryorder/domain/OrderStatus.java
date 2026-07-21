package com.shouka.recoveryorder.domain;

public enum OrderStatus {
    DRAFT,
    QUOTED,
    SUBMITTED,
    RISK_REVIEWING,
    VERIFYING,
    VERIFIED,
    SETTLING,
    PAID,
    INVENTORIED,
    COMPLETED,
    VERIFY_FAILED,
    REJECTED,
    FROZEN,
    APPEALING,
    PAYMENT_FAILED,
    CLOSED,
    REFUNDED
}
