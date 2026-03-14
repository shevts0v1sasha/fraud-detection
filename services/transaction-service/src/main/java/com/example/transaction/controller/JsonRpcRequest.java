package com.example.transaction.controller;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record JsonRpcRequest(
        @NotBlank String jsonrpc,
        @NotBlank String method,
        @NotNull JsonNode params,
        @NotNull Object id
) {
}
