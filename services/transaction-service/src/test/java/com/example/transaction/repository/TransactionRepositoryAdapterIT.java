package com.example.transaction.repository;

import com.example.transaction.domain.Money;
import com.example.transaction.domain.Transaction;
import com.example.transaction.domain.TransactionStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {
        "spring.task.scheduling.enabled=false",
        "spring.kafka.bootstrap-servers=localhost:9092"
})
class TransactionRepositoryAdapterIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private TransactionRepositoryAdapter transactionRepositoryAdapter;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private UUID accountId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("DELETE FROM transactions");
        jdbcTemplate.update("DELETE FROM accounts");
        jdbcTemplate.update("DELETE FROM users");

        UUID userId = UUID.randomUUID();
        accountId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO users(id, email, created_at) VALUES (?, ?, NOW())",
                userId, "repo-test@example.com"
        );
        jdbcTemplate.update(
                "INSERT INTO accounts(id, user_id, balance, currency, status, created_at) VALUES (?, ?, ?, ?, ?, NOW())",
                accountId, userId, new BigDecimal("1000.00"), "EUR", "ACTIVE"
        );
    }

    @Test
    void savesAndReadsByIdempotencyKey() {
        Transaction tx = new Transaction(
                UUID.randomUUID(),
                accountId,
                new Money(new BigDecimal("99.90"), "EUR"),
                "merchant-1",
                TransactionStatus.APPROVED,
                "idem-123",
                Instant.now()
        );
        transactionRepositoryAdapter.save(tx);

        var found = transactionRepositoryAdapter.findByIdempotencyKey("idem-123");
        assertThat(found).isPresent();
        assertThat(found.get().merchantId()).isEqualTo("merchant-1");
    }

    @Test
    void listsByAccountWithOffsetAndLimit() {
        for (int i = 0; i < 3; i++) {
            transactionRepositoryAdapter.save(new Transaction(
                    UUID.randomUUID(),
                    accountId,
                    new Money(new BigDecimal("1.00"), "EUR"),
                    "m-" + i,
                    TransactionStatus.APPROVED,
                    "idem-list-" + i + "-" + UUID.randomUUID(),
                    Instant.now().plusSeconds(i)
            ));
        }

        var result = transactionRepositoryAdapter.listByAccount(accountId, 0, 2);
        assertThat(result).hasSize(2);
    }
}
