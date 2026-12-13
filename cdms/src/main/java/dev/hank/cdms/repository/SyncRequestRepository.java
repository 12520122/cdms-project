package dev.hank.cdms.repository;

import dev.hank.cdms.entity.SyncRequestEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface SyncRequestRepository extends JpaRepository<SyncRequestEntity, Long> {

    boolean existsByIdempotencyKey(String idempotencyKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<SyncRequestEntity> findLockedByRequestId(long requestId);

    // An absent row cannot be locked with SELECT FOR UPDATE.
    @Query(value = "select 1 from pg_advisory_xact_lock(:namespace, hashtext(:key))", nativeQuery = true)
    int lockKey(int namespace, String key);

    @Query(value = """
            select exists (
                select 1 from sync_requests
                where status in ('PROCESSING', 'UNKNOWN_TIMEOUT', 'MANUAL_REVIEW')
                  and (product_id = :productId or request_payload->>'partnerSKU' = :partnerSku)
            )
            """, nativeQuery = true)
    boolean hasPendingRequest(Integer productId, String partnerSku);

    @Query(value = """
            select * from sync_requests
            where idempotency_key = :key and operation = :operation
              and (operation = 'CREATE' or product_id = :productId)
              and request_payload = cast(:json as jsonb)
            """, nativeQuery = true)
    Optional<SyncRequestEntity> findMatching(String key, String operation, Integer productId, String json);

    @Query(value = """
            select * from sync_requests
            where status in ('UNKNOWN_TIMEOUT', 'PROCESSING') and next_attempt <= now()
            order by next_attempt, request_id limit 1 for update skip locked
            """, nativeQuery = true)
    Optional<SyncRequestEntity> findNextForRecovery();

    @Query(value = "select encode(sha256(convert_to(cast(cast(:json as jsonb) as text), 'UTF8')), 'hex')",
            nativeQuery = true)
    String hashPayload(String json);
}
