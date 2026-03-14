package com.example.transaction.controller;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ListTransactionsParams(
        @NotNull UUID accountId,
        @Min(0) int offset,
        @Min(1) @Max(200) int limit
) {
    public ListTransactionsParams {
        if (limit == 0) {
            limit = 50;
        }
    }
}
