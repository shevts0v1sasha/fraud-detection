package com.example.transaction.controller;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CancelTransactionParams(
        @NotNull UUID transactionId
) {
}
