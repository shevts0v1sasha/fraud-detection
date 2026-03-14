package com.example.transaction.controller;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record GetTransactionParams(
        @NotNull UUID transactionId
) {
}
