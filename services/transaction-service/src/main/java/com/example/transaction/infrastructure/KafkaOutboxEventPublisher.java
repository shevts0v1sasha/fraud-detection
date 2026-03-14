package com.example.transaction.infrastructure;

import com.example.transaction.application.port.EventPublisherPort;
import com.example.transaction.domain.OutboxEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class KafkaOutboxEventPublisher implements EventPublisherPort {
    private final KafkaTemplate<String, String> kafkaTemplate;

    public KafkaOutboxEventPublisher(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Override
    public void publish(OutboxEvent event) {
        kafkaTemplate.send("transactions.raw", event.aggregateId().toString(), event.payload()).join();
    }
}
