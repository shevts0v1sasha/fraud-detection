package com.example.transaction.application.port;

import com.example.transaction.domain.Account;

import java.util.Optional;
import java.util.UUID;

public interface AccountRepositoryPort {
    Optional<Account> findById(UUID id);

    Account save(Account account);
}
