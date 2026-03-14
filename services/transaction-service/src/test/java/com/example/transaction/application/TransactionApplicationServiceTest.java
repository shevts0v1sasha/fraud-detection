package com.example.transaction.application;

import com.example.transaction.application.port.AccountRepositoryPort;
import com.example.transaction.application.port.AdvisoryLockPort;
import com.example.transaction.application.port.OutboxRepositoryPort;
import com.example.transaction.application.port.TransactionRepositoryPort;
import com.example.transaction.domain.Account;
import com.example.transaction.domain.AccountStatus;
import com.example.transaction.domain.Money;
import com.example.transaction.domain.Transaction;
import com.example.transaction.domain.TransactionStatus;
import com.example.transaction.exception.BusinessException;
import com.example.transaction.exception.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionApplicationServiceTest {

    @Mock
    private AccountRepositoryPort accountRepository;
    @Mock
    private TransactionRepositoryPort transactionRepository;
    @Mock
    private OutboxRepositoryPort outboxRepository;
    @Mock
    private AdvisoryLockPort advisoryLockPort;

    private TransactionApplicationService service;

    @BeforeEach
    void setUp() {
        service = new TransactionApplicationService(
                accountRepository,
                transactionRepository,
                outboxRepository,
                advisoryLockPort,
                new ObjectMapper(),
                new SimpleMeterRegistry()
        );
    }

    @Test
    void createTransactionReturnsExistingWhenIdempotencyKeyAlreadyExists() {
        UUID txId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        Transaction existing = new Transaction(
                txId,
                accountId,
                new Money(new BigDecimal("10.00"), "EUR"),
                "amazon",
                TransactionStatus.APPROVED,
                "idemp-1",
                Instant.now()
        );
        when(transactionRepository.findByIdempotencyKey("idemp-1")).thenReturn(Optional.of(existing));

        TransactionResult result = service.createTransaction(new CreateTransactionCommand(
                accountId,
                new BigDecimal("10.00"),
                "EUR",
                "amazon",
                "idemp-1"
        ));

        assertThat(result.id()).isEqualTo(txId);
        verify(transactionRepository).findByIdempotencyKey("idemp-1");
    }

    @Test
    void createTransactionThrowsInsufficientFunds() {
        UUID accountId = UUID.randomUUID();
        Account account = new Account(
                accountId,
                UUID.randomUUID(),
                new Money(new BigDecimal("5.00"), "EUR"),
                AccountStatus.ACTIVE,
                Instant.now()
        );
        when(transactionRepository.findByIdempotencyKey("idemp-2")).thenReturn(Optional.empty());
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> service.createTransaction(new CreateTransactionCommand(
                accountId,
                new BigDecimal("10.00"),
                "EUR",
                "shop",
                "idemp-2"
        )))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ErrorCode.INSUFFICIENT_FUNDS));
    }

    @Test
    void createTransactionDebitsAccountAndStoresOutboxEvent() {
        UUID accountId = UUID.randomUUID();
        Account account = new Account(
                accountId,
                UUID.randomUUID(),
                new Money(new BigDecimal("100.00"), "EUR"),
                AccountStatus.ACTIVE,
                Instant.now()
        );

        when(transactionRepository.findByIdempotencyKey("idemp-3")).thenReturn(Optional.empty());
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TransactionResult result = service.createTransaction(new CreateTransactionCommand(
                accountId,
                new BigDecimal("25.00"),
                "EUR",
                "amazon",
                "idemp-3"
        ));

        ArgumentCaptor<Account> accountCaptor = ArgumentCaptor.forClass(Account.class);
        verify(accountRepository).save(accountCaptor.capture());
        assertThat(accountCaptor.getValue().balance().amount()).isEqualByComparingTo("75.00");
        assertThat(result.status()).isEqualTo(TransactionStatus.APPROVED);
        verify(outboxRepository).save(any());
    }
}
