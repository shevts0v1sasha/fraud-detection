package com.example.transaction.repository;

import com.example.transaction.application.port.TransactionRepositoryPort;
import com.example.transaction.domain.Transaction;
import com.example.transaction.repository.jpa.TransactionJpaRepository;
import com.example.transaction.repository.mapper.TransactionMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class TransactionRepositoryAdapter implements TransactionRepositoryPort {
    private final TransactionJpaRepository transactionJpaRepository;

    public TransactionRepositoryAdapter(TransactionJpaRepository transactionJpaRepository) {
        this.transactionJpaRepository = transactionJpaRepository;
    }

    @Override
    public Optional<Transaction> findById(UUID id) {
        return transactionJpaRepository.findById(id).map(TransactionMapper::toDomain);
    }

    @Override
    public Optional<Transaction> findByIdempotencyKey(String idempotencyKey) {
        return transactionJpaRepository.findByIdempotencyKey(idempotencyKey).map(TransactionMapper::toDomain);
    }

    @Override
    public Transaction save(Transaction transaction) {
        return TransactionMapper.toDomain(transactionJpaRepository.save(TransactionMapper.toEntity(transaction)));
    }

    @Override
    public List<Transaction> listByAccount(UUID accountId, int offset, int limit) {
        return transactionJpaRepository.findPageByAccountId(accountId, offset, limit)
                .stream()
                .map(TransactionMapper::toDomain)
                .toList();
    }
}
