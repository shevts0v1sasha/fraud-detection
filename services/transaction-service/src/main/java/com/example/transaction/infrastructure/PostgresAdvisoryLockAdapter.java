package com.example.transaction.infrastructure;

import com.example.transaction.application.port.AdvisoryLockPort;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class PostgresAdvisoryLockAdapter implements AdvisoryLockPort {
    private final EntityManager entityManager;

    public PostgresAdvisoryLockAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void lockAccount(UUID accountId) {
        entityManager.createNativeQuery("SELECT pg_advisory_xact_lock(hashtextextended(:accountId, 42))")
                .setParameter("accountId", accountId.toString())
                .getSingleResult();
    }
}
