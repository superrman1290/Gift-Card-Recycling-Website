package com.shouka.common.util;

public final class Masking {

    private Masking() {
    }

    public static String mobile(String mobile) {
        if (mobile == null || mobile.length() < 7) {
            return "****";
        }
        return mobile.substring(0, 3) + "****" + mobile.substring(mobile.length() - 4);
    }

    public static String idCard(String idCardNo) {
        if (idCardNo == null || idCardNo.length() < 8) {
            return "****";
        }
        return idCardNo.substring(0, 3)
                + "*".repeat(idCardNo.length() - 7)
                + idCardNo.substring(idCardNo.length() - 4);
    }

    public static String account(String accountNo) {
        if (accountNo == null || accountNo.length() < 7) {
            return "****";
        }
        int prefixLength = Math.min(3, accountNo.length() - 4);
        return accountNo.substring(0, prefixLength)
                + "*".repeat(Math.max(4, accountNo.length() - prefixLength - 4))
                + accountNo.substring(accountNo.length() - 4);
    }
}
