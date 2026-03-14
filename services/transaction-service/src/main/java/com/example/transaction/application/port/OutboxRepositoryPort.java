package com.example.transaction.application.port;

import com.example.transaction.domain.OutboxEvent;

import java.util.List;

public interface OutboxRepositoryPort {
    OutboxEvent save(OutboxEvent event);

    List<OutboxEvent> lockNextBatch(int limit);

    void saveAll(List<OutboxEvent> events);
}
