package dev.hank.vietful.repository;

import dev.hank.vietful.entity.WebhookSubscriber;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface WebhookSubscriberRepository extends JpaRepository<WebhookSubscriber, Long> {
    boolean existsByEndpoint(String endpoint);

    @Query(value = "select 1 from pg_advisory_xact_lock(2, hashtext(:endpoint))", nativeQuery = true)
    int lockEndpoint(String endpoint);
}
