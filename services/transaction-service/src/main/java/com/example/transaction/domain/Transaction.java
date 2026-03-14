package com.example.transaction.domain;

import java.time.Instant;
import java.util.UUID;

public record Transaction(
        UUID id,
        UUID accountId,
        Money amount,
        String merchantId,
        TransactionStatus status,
        String idempotencyKey,
        Instant createdAt
) {
    public Transaction withStatus(TransactionStatus nextStatus) {
        return new Transaction(id, accountId, amount, merchantId, nextStatus, idempotencyKey, createdAt);
    }
}
