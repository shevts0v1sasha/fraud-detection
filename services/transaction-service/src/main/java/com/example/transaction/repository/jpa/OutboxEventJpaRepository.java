package com.example.transaction.repository.jpa;

import com.example.transaction.domain.OutboxEventStatus;
import com.example.transaction.repository.entity.OutboxEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface OutboxEventJpaRepository extends JpaRepository<OutboxEventEntity, UUID> {

    @Query(value = """
            SELECT *
            FROM outbox_events
            WHERE status = :status
            ORDER BY created_at
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<OutboxEventEntity> lockNextBatch(
            @Param("status") String status,
            @Param("limit") int limit
    );

    default List<OutboxEventEntity> lockNextBatchNew(int limit) {
        return lockNextBatch(OutboxEventStatus.NEW.name(), limit);
    }
}
