package com.example.transaction.domain;

import java.time.Instant;
import java.util.UUID;

public record OutboxEvent(
        UUID id,
        String aggregateType,
        UUID aggregateId,
        String eventType,
        String payload,
        OutboxEventStatus status,
        Instant createdAt
) {
    public OutboxEvent asSent() {
        return new OutboxEvent(id, aggregateType, aggregateId, eventType, payload, OutboxEventStatus.SENT, createdAt);
    }
}
