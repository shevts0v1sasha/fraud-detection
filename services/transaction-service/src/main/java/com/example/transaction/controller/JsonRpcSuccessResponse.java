package com.example.transaction.controller;

public record JsonRpcSuccessResponse(
        String jsonrpc,
        Object result,
        Object id
) {
    public static JsonRpcSuccessResponse of(Object result, Object id) {
        return new JsonRpcSuccessResponse("2.0", result, id);
    }
}
