package com.example.transaction.repository;

import com.example.transaction.application.port.OutboxRepositoryPort;
import com.example.transaction.domain.OutboxEvent;
import com.example.transaction.repository.jpa.OutboxEventJpaRepository;
import com.example.transaction.repository.mapper.OutboxEventMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class OutboxRepositoryAdapter implements OutboxRepositoryPort {
    private final OutboxEventJpaRepository outboxEventJpaRepository;

    public OutboxRepositoryAdapter(OutboxEventJpaRepository outboxEventJpaRepository) {
        this.outboxEventJpaRepository = outboxEventJpaRepository;
    }

    @Override
    public OutboxEvent save(OutboxEvent event) {
        return OutboxEventMapper.toDomain(outboxEventJpaRepository.save(OutboxEventMapper.toEntity(event)));
    }

    @Override
    public List<OutboxEvent> lockNextBatch(int limit) {
        return outboxEventJpaRepository.lockNextBatchNew(limit)
                .stream()
                .map(OutboxEventMapper::toDomain)
                .toList();
    }

    @Override
    public void saveAll(List<OutboxEvent> events) {
        outboxEventJpaRepository.saveAll(events.stream().map(OutboxEventMapper::toEntity).toList());
    }
}
