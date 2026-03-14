package com.example.transaction.application.port;

import com.example.transaction.domain.Transaction;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransactionRepositoryPort {
    Optional<Transaction> findById(UUID id);

    Optional<Transaction> findByIdempotencyKey(String idempotencyKey);

    Transaction save(Transaction transaction);

    List<Transaction> listByAccount(UUID accountId, int offset, int limit);
}
