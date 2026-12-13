package dev.hank.vietful.repository;

import dev.hank.vietful.entity.WebhookDelivery;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface WebhookDeliveryRepository extends JpaRepository<WebhookDelivery, Long> {
    @Query(value = """
            select * from webhook_deliveries
            where not delivered and attempts < 5 and next_attempt <= now()
            order by next_attempt, id limit 1 for update skip locked
            """, nativeQuery = true)
    Optional<WebhookDelivery> nextDue();
}
