package com.example.transaction.application;

import com.example.transaction.application.port.AccountRepositoryPort;
import com.example.transaction.application.port.AdvisoryLockPort;
import com.example.transaction.application.port.OutboxRepositoryPort;
import com.example.transaction.application.port.TransactionRepositoryPort;
import com.example.transaction.domain.AccountStatus;
import com.example.transaction.domain.Money;
import com.example.transaction.domain.OutboxEvent;
import com.example.transaction.domain.OutboxEventStatus;
import com.example.transaction.domain.Transaction;
import com.example.transaction.domain.TransactionStatus;
import com.example.transaction.exception.BusinessException;
import com.example.transaction.exception.ErrorCode;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class TransactionApplicationService {
    private final AccountRepositoryPort accountRepository;
    private final TransactionRepositoryPort transactionRepository;
    private final OutboxRepositoryPort outboxRepository;
    private final AdvisoryLockPort advisoryLockPort;
    private final ObjectMapper objectMapper;
    private final Counter transactionsCreatedCounter;
    private final Counter transactionsFailedCounter;
    private final Timer transactionLatency;

    public TransactionApplicationService(
            AccountRepositoryPort accountRepository,
            TransactionRepositoryPort transactionRepository,
            OutboxRepositoryPort outboxRepository,
            AdvisoryLockPort advisoryLockPort,
            ObjectMapper objectMapper,
            MeterRegistry meterRegistry
    ) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.outboxRepository = outboxRepository;
        this.advisoryLockPort = advisoryLockPort;
        this.objectMapper = objectMapper;
        this.transactionsCreatedCounter = meterRegistry.counter("transactions_created_total");
        this.transactionsFailedCounter = meterRegistry.counter("transactions_failed_total");
        this.transactionLatency = meterRegistry.timer("transaction_latency");
    }

    @Transactional
    public TransactionResult createTransaction(CreateTransactionCommand command) {
        Timer.Sample sample = Timer.start();
        try {
            var existing = transactionRepository.findByIdempotencyKey(command.idempotencyKey());
            if (existing.isPresent()) {
                return map(existing.get());
            }

            advisoryLockPort.lockAccount(command.accountId());

            var account = accountRepository.findById(command.accountId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REQUEST, "ACCOUNT_NOT_FOUND"));

            if (account.status() != AccountStatus.ACTIVE) {
                throw new BusinessException(ErrorCode.ACCOUNT_BLOCKED, "ACCOUNT_BLOCKED");
            }
            if (!account.balance().currency().equalsIgnoreCase(command.currency())) {
                throw new BusinessException(ErrorCode.INVALID_REQUEST, "CURRENCY_MISMATCH");
            }

            var amount = new Money(command.amount(), command.currency());
            if (account.balance().amount().compareTo(amount.amount()) < 0) {
                throw new BusinessException(ErrorCode.INSUFFICIENT_FUNDS, "INSUFFICIENT_FUNDS");
            }

            var updatedAccount = account.debit(amount);
            accountRepository.save(updatedAccount);

            var now = Instant.now();
            var transaction = new Transaction(
                    UUID.randomUUID(),
                    command.accountId(),
                    amount,
                    command.merchantId(),
                    TransactionStatus.APPROVED,
                    command.idempotencyKey(),
                    now
            );
            var saved = transactionRepository.save(transaction);

            var outbox = new OutboxEvent(
                    UUID.randomUUID(),
                    "Transaction",
                    saved.id(),
                    "TransactionCreated",
                    buildCreatedPayload(saved, now),
                    OutboxEventStatus.NEW,
                    now
            );
            outboxRepository.save(outbox);
            transactionsCreatedCounter.increment();
            return map(saved);
        } catch (BusinessException ex) {
            transactionsFailedCounter.increment();
            throw ex;
        } finally {
            sample.stop(transactionLatency);
        }
    }

    @Transactional(readOnly = true)
    public TransactionResult getTransaction(UUID transactionId) {
        return transactionRepository.findById(transactionId)
                .map(this::map)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REQUEST, "TRANSACTION_NOT_FOUND"));
    }

    @Transactional(readOnly = true)
    public List<TransactionResult> listTransactions(UUID accountId, int offset, int limit) {
        if (limit <= 0 || limit > 200 || offset < 0) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "INVALID_PAGINATION");
        }
        return transactionRepository.listByAccount(accountId, offset, limit)
                .stream()
                .map(this::map)
                .toList();
    }

    @Transactional
    public TransactionResult cancelTransaction(UUID transactionId) {
        var transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REQUEST, "TRANSACTION_NOT_FOUND"));

        if (transaction.status() == TransactionStatus.CANCELLED) {
            return map(transaction);
        }
        if (transaction.status() != TransactionStatus.APPROVED) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "ONLY_APPROVED_CAN_BE_CANCELLED");
        }

        advisoryLockPort.lockAccount(transaction.accountId());

        var account = accountRepository.findById(transaction.accountId())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REQUEST, "ACCOUNT_NOT_FOUND"));
        var updatedAccount = account.credit(transaction.amount());
        accountRepository.save(updatedAccount);

        var cancelled = transactionRepository.save(transaction.withStatus(TransactionStatus.CANCELLED));
        var now = Instant.now();
        outboxRepository.save(new OutboxEvent(
                UUID.randomUUID(),
                "Transaction",
                cancelled.id(),
                "TransactionCancelled",
                buildCancelledPayload(cancelled, now),
                OutboxEventStatus.NEW,
                now
        ));
        return map(cancelled);
    }

    private String buildCreatedPayload(Transaction transaction, Instant now) {
        return serialize(Map.of(
                "transactionId", transaction.id().toString(),
                "accountId", transaction.accountId().toString(),
                "amount", transaction.amount().amount(),
                "currency", transaction.amount().currency(),
                "merchantId", transaction.merchantId(),
                "timestamp", now.toString()
        ));
    }

    private String buildCancelledPayload(Transaction transaction, Instant now) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("transactionId", transaction.id().toString());
        payload.put("accountId", transaction.accountId().toString());
        payload.put("timestamp", now.toString());
        payload.put("status", transaction.status().name());
        return serialize(payload);
    }

    private String serialize(Map<String, Object> payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "PAYLOAD_SERIALIZATION_ERROR");
        }
    }

    private TransactionResult map(Transaction transaction) {
        return new TransactionResult(
                transaction.id(),
                transaction.accountId(),
                transaction.amount().amount(),
                transaction.amount().currency(),
                transaction.merchantId(),
                transaction.status(),
                transaction.idempotencyKey(),
                transaction.createdAt()
        );
    }
}
