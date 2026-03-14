package com.example.transaction.repository;

import com.example.transaction.application.port.AccountRepositoryPort;
import com.example.transaction.domain.Account;
import com.example.transaction.repository.jpa.AccountJpaRepository;
import com.example.transaction.repository.mapper.AccountMapper;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class AccountRepositoryAdapter implements AccountRepositoryPort {
    private final AccountJpaRepository accountJpaRepository;

    public AccountRepositoryAdapter(AccountJpaRepository accountJpaRepository) {
        this.accountJpaRepository = accountJpaRepository;
    }

    @Override
    public Optional<Account> findById(UUID id) {
        return accountJpaRepository.findById(id).map(AccountMapper::toDomain);
    }

    @Override
    public Account save(Account account) {
        return AccountMapper.toDomain(accountJpaRepository.save(AccountMapper.toEntity(account)));
    }
}
