package com.example.transaction.exception;

public enum ErrorCode {
    INSUFFICIENT_FUNDS(-32001),
    ACCOUNT_BLOCKED(-32002),
    INVALID_REQUEST(-32003);

    private final int code;

    ErrorCode(int code) {
        this.code = code;
    }

    public int code() {
        return code;
    }
}
