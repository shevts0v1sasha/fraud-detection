package com.example.transaction.outbox;

import com.example.transaction.application.OutboxPublisherService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OutboxWorker {
    private static final Logger log = LoggerFactory.getLogger(OutboxWorker.class);

    private final OutboxPublisherService outboxPublisherService;
    private final int batchSize;

    public OutboxWorker(
            OutboxPublisherService outboxPublisherService,
            @Value("${transaction.outbox.batch-size:100}") int batchSize
    ) {
        this.outboxPublisherService = outboxPublisherService;
        this.batchSize = batchSize;
    }

    @Scheduled(fixedDelayString = "${transaction.outbox.poll-delay-ms:1000}")
    public void process() {
        int sent = outboxPublisherService.publishNewEvents(batchSize);
        if (sent > 0) {
            log.info("Outbox worker published {} events", sent);
        }
    }
}
