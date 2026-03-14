package com.example.transaction.controller;

public record JsonRpcErrorResponse(
        String jsonrpc,
        JsonRpcError error,
        Object id
) {
    public static JsonRpcErrorResponse of(int code, String message, Object id) {
        return new JsonRpcErrorResponse("2.0", new JsonRpcError(code, message), id);
    }
}
