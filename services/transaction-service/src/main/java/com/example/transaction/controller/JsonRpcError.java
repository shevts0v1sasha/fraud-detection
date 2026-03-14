package com.example.transaction.controller;

public record JsonRpcError(
        int code,
        String message
) {
}
