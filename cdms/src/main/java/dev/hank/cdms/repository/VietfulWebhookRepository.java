package dev.hank.cdms.repository;

import dev.hank.cdms.entity.VietfulWebhookEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface VietfulWebhookRepository extends JpaRepository<VietfulWebhookEntity, Long> {
    Optional<VietfulWebhookEntity> findByEventId(UUID eventId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<VietfulWebhookEntity> findLockedById(Long id);

    @Query(value = """
            select * from vietful_webhooks
            where processed_at is null and next_attempt <= now()
            order by next_attempt, id limit 1 for update skip locked
            """, nativeQuery = true)
    Optional<VietfulWebhookEntity> nextDue();
}
