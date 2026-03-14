package com.example.transaction.application;

import com.example.transaction.domain.TransactionStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransactionResult(
        UUID id,
        UUID accountId,
        BigDecimal amount,
        String currency,
        String merchantId,
        TransactionStatus status,
        String idempotencyKey,
        Instant createdAt
) {
}
