package com.example.transaction.repository.mapper;

import com.example.transaction.domain.Account;
import com.example.transaction.domain.Money;
import com.example.transaction.repository.entity.AccountEntity;

public final class AccountMapper {
    private AccountMapper() {
    }

    public static Account toDomain(AccountEntity entity) {
        return new Account(
                entity.getId(),
                entity.getUserId(),
                new Money(entity.getBalance(), entity.getCurrency()),
                entity.getStatus(),
                entity.getCreatedAt()
        );
    }

    public static AccountEntity toEntity(Account domain) {
        AccountEntity entity = new AccountEntity();
        entity.setId(domain.id());
        entity.setUserId(domain.userId());
        entity.setBalance(domain.balance().amount());
        entity.setCurrency(domain.balance().currency());
        entity.setStatus(domain.status());
        entity.setCreatedAt(domain.createdAt());
        return entity;
    }
}
