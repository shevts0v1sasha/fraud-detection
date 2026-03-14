package com.example.transaction.repository.jpa;

import com.example.transaction.repository.entity.TransactionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransactionJpaRepository extends JpaRepository<TransactionEntity, UUID> {
    Optional<TransactionEntity> findByIdempotencyKey(String idempotencyKey);

    @Query(value = """
            SELECT *
            FROM transactions
            WHERE account_id = :accountId
            ORDER BY created_at DESC
            LIMIT :limit OFFSET :offset
            """, nativeQuery = true)
    List<TransactionEntity> findPageByAccountId(
            @Param("accountId") UUID accountId,
            @Param("offset") int offset,
            @Param("limit") int limit
    );
}
