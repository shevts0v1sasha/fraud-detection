package com.example.transaction.application.port;

import com.example.transaction.domain.OutboxEvent;

public interface EventPublisherPort {
    void publish(OutboxEvent event);
}
