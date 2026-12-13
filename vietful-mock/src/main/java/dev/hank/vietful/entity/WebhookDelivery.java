package dev.hank.vietful.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;

@Entity
@Table(name = "webhook_deliveries")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WebhookDelivery {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String endpoint;
    @JdbcTypeCode(SqlTypes.JSON)
    private JsonNode payload;
    private Instant nextAttempt;
    private int attempts;
    private boolean delivered;

    public WebhookDelivery(String endpoint, JsonNode payload) {
        this.endpoint = endpoint;
        this.payload = payload;
        this.nextAttempt = Instant.now();
    }

    public void claim() {
        attempts++;
        nextAttempt = Instant.now().plusSeconds(30);
    }

    public void finish(boolean success) {
        delivered = success;
        if (!success) {
            nextAttempt = Instant.now().plusSeconds(1L << attempts);
        }
    }
}
