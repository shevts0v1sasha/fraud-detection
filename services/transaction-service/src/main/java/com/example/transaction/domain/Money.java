package com.example.transaction.domain;

import java.math.BigDecimal;
import java.util.Objects;

public record Money(BigDecimal amount, String currency) {

    public Money {
        Objects.requireNonNull(amount, "amount is required");
        Objects.requireNonNull(currency, "currency is required");
        if (amount.scale() > 2) {
            throw new IllegalArgumentException("amount supports up to 2 decimal places");
        }
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("amount cannot be negative");
        }
        currency = currency.toUpperCase();
    }

    public Money subtract(Money other) {
        requireSameCurrency(other);
        var result = amount.subtract(other.amount);
        if (result.signum() < 0) {
            throw new IllegalArgumentException("insufficient amount");
        }
        return new Money(result, currency);
    }

    public Money add(Money other) {
        requireSameCurrency(other);
        return new Money(amount.add(other.amount), currency);
    }

    private void requireSameCurrency(Money other) {
        if (!currency.equalsIgnoreCase(other.currency)) {
            throw new IllegalArgumentException("currency mismatch");
        }
    }
}
