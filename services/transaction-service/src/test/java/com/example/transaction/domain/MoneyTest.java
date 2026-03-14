package com.example.transaction.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    @Test
    void subtractReturnsUpdatedAmount() {
        Money initial = new Money(new BigDecimal("100.00"), "EUR");
        Money result = initial.subtract(new Money(new BigDecimal("40.00"), "EUR"));
        assertThat(result.amount()).isEqualByComparingTo("60.00");
    }

    @Test
    void subtractThrowsForInsufficientAmount() {
        Money initial = new Money(new BigDecimal("10.00"), "EUR");
        assertThatThrownBy(() -> initial.subtract(new Money(new BigDecimal("11.00"), "EUR")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("insufficient amount");
    }
}
