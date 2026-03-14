package com.example.transaction.repository.mapper;

import com.example.transaction.domain.OutboxEvent;
import com.example.transaction.repository.entity.OutboxEventEntity;

public final class OutboxEventMapper {
    private OutboxEventMapper() {
    }

    public static OutboxEvent toDomain(OutboxEventEntity entity) {
        return new OutboxEvent(
                entity.getId(),
                entity.getAggregateType(),
                entity.getAggregateId(),
                entity.getEventType(),
                entity.getPayload(),
                entity.getStatus(),
                entity.getCreatedAt()
        );
    }

    public static OutboxEventEntity toEntity(OutboxEvent domain) {
        OutboxEventEntity entity = new OutboxEventEntity();
        entity.setId(domain.id());
        entity.setAggregateType(domain.aggregateType());
        entity.setAggregateId(domain.aggregateId());
        entity.setEventType(domain.eventType());
        entity.setPayload(domain.payload());
        entity.setStatus(domain.status());
        entity.setCreatedAt(domain.createdAt());
        return entity;
    }
}
