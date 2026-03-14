package com.example.transaction.domain;

import java.time.Instant;
import java.util.UUID;

public record Account(
        UUID id,
        UUID userId,
        Money balance,
        AccountStatus status,
        Instant createdAt
) {
    public Account debit(Money amount) {
        return new Account(id, userId, balance.subtract(amount), status, createdAt);
    }

    public Account credit(Money amount) {
        return new Account(id, userId, balance.add(amount), status, createdAt);
    }
}
