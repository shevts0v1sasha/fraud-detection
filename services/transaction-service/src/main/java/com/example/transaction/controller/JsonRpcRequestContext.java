package com.example.transaction.controller;

public final class JsonRpcRequestContext {
    private static final ThreadLocal<Object> REQUEST_ID = new ThreadLocal<>();

    private JsonRpcRequestContext() {
    }

    public static void setRequestId(Object id) {
        REQUEST_ID.set(id);
    }

    public static Object getRequestId() {
        return REQUEST_ID.get();
    }

    public static void clear() {
        REQUEST_ID.remove();
    }
}
