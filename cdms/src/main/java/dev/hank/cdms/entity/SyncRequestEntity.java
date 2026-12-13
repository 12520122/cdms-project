package dev.hank.cdms.entity;

import dev.hank.cdms.core.enums.ProductOperation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnTransformer;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "sync_requests")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SyncRequestEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long requestId;

    private String idempotencyKey;
    private Integer productId;

    // Historical requests can contain retired operations.
    private String operation;

    @Column(columnDefinition = "jsonb")
    @ColumnTransformer(write = "cast(? as jsonb)")
    private String requestPayload;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 64)
    private String requestHash;

    private String partnerTransactionId;
    private boolean writeAcknowledged;
    private String status;
    private int retryCount;
    private Instant nextAttempt;
    private Instant updatedAt;
    private String errorMessage;
    private Integer responseCode;

    @Column(columnDefinition = "jsonb")
    @ColumnTransformer(write = "cast(? as jsonb)")
    private String responsePayload;

    public SyncRequestEntity(String key, ProductOperation operation, Integer productId,
                             String requestPayload, String requestHash) {
        this.idempotencyKey = key;
        this.operation = operation.name();
        this.productId = productId;
        this.requestPayload = requestPayload;
        this.requestHash = requestHash;
        this.status = "PROCESSING";
        this.updatedAt = Instant.now();
        this.nextAttempt = updatedAt.plusSeconds(60);
    }

    public void recordWrite(String trace, Integer acceptedId) {
        partnerTransactionId = trace;
        writeAcknowledged = acceptedId != null;
        if (acceptedId != null) {
            productId = acceptedId;
        }
        updatedAt = Instant.now();
    }

    public void claimForRecovery() {
        status = "UNKNOWN_TIMEOUT";
        retryCount++;
        updatedAt = Instant.now();
        nextAttempt = updatedAt.plusSeconds(60);
    }

    public void finish(Integer confirmedId, String status, int code, String response, String error) {
        if (productId == null) {
            productId = confirmedId;
        }
        this.status = status;
        responseCode = code;
        responsePayload = response;
        errorMessage = error;
        updatedAt = Instant.now();
        nextAttempt = updatedAt.plusSeconds(10);
    }
}
