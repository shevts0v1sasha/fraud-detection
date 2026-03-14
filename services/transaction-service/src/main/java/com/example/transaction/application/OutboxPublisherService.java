package com.example.transaction.application;

import com.example.transaction.application.port.EventPublisherPort;
import com.example.transaction.application.port.OutboxRepositoryPort;
import com.example.transaction.domain.OutboxEvent;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class OutboxPublisherService {
    private final OutboxRepositoryPort outboxRepository;
    private final EventPublisherPort eventPublisher;

    public OutboxPublisherService(OutboxRepositoryPort outboxRepository, EventPublisherPort eventPublisher) {
        this.outboxRepository = outboxRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public int publishNewEvents(int batchSize) {
        List<OutboxEvent> events = outboxRepository.lockNextBatch(batchSize);
        if (events.isEmpty()) {
            return 0;
        }

        List<OutboxEvent> sent = new ArrayList<>();
        for (OutboxEvent event : events) {
            eventPublisher.publish(event);
            sent.add(event.asSent());
        }
        outboxRepository.saveAll(sent);
        return sent.size();
    }
}
