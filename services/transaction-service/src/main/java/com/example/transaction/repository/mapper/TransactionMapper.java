package com.example.transaction.repository.mapper;

import com.example.transaction.domain.Money;
import com.example.transaction.domain.Transaction;
import com.example.transaction.repository.entity.TransactionEntity;

public final class TransactionMapper {
    private TransactionMapper() {
    }

    public static Transaction toDomain(TransactionEntity entity) {
        return new Transaction(
                entity.getId(),
                entity.getAccountId(),
                new Money(entity.getAmount(), entity.getCurrency()),
                entity.getMerchantId(),
                entity.getStatus(),
                entity.getIdempotencyKey(),
                entity.getCreatedAt()
        );
    }

    public static TransactionEntity toEntity(Transaction domain) {
        TransactionEntity entity = new TransactionEntity();
        entity.setId(domain.id());
        entity.setAccountId(domain.accountId());
        entity.setAmount(domain.amount().amount());
        entity.setCurrency(domain.amount().currency());
        entity.setMerchantId(domain.merchantId());
        entity.setStatus(domain.status());
        entity.setIdempotencyKey(domain.idempotencyKey());
        entity.setCreatedAt(domain.createdAt());
        return entity;
    }
}
