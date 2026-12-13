package dev.hank.cdms.entity;

import dev.hank.cdms.restapi.controller.uidto.request.VietfulWebhook;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;

@Entity
@Table(name = "vietful_webhooks")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VietfulWebhookEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private UUID eventId;
    private String eventType;
    private int productId;
    private String partnerSku;
    @JdbcTypeCode(SqlTypes.JSON)
    private JsonNode product;
    private int attempts;
    private Instant nextAttempt;
    private Instant processedAt;

    public VietfulWebhookEntity(VietfulWebhook event) {
        eventId = event.eventId();
        eventType = event.eventType();
        product = event.product();
        productId = product.get("productId").asInt();
        partnerSku = product.get("partnerSKU").asString();
        nextAttempt = Instant.now();
    }

    public void claim() {
        attempts++;
        nextAttempt = Instant.now().plusSeconds(30);
    }

    public void retry() {
        nextAttempt = Instant.now().plusSeconds(1L << Math.min(attempts, 8));
    }

    public void complete() {
        processedAt = Instant.now();
    }
}
