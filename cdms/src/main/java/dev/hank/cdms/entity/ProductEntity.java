package dev.hank.cdms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.Version;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.domain.Persistable;
import tools.jackson.databind.JsonNode;

@Entity
@Table(name = "products")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProductEntity implements Persistable<Integer> {

    @Id
    @Column(name = "product_id")
    private Integer id;

    @Version
    private long revision;

    @Setter
    @Column(nullable = false)
    private String partnerSku;

    @Setter
    private String sku;

    @Setter
    private String productName;

    @Setter
    private String unitCode;

    @Setter
    private String unitName;

    @Setter
    @Column(name = "is_active")
    private Boolean active;

    @Setter
    @JdbcTypeCode(SqlTypes.JSON)
    private JsonNode categories;

    @Setter
    @JdbcTypeCode(SqlTypes.JSON)
    private JsonNode productUnits;

    @Setter
    @JdbcTypeCode(SqlTypes.JSON)
    private JsonNode additionalFields;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 64)
    private String payloadHash;

    private String lastTransactionId;
    private Instant updatedAt;

    public ProductEntity(int id) {
        this.id = id;
    }

    public void recordSync(String hash, String transactionId) {
        this.payloadHash = hash;
        this.lastTransactionId = transactionId;
        this.updatedAt = Instant.now();
    }

    @Transient
    private boolean isNew = true;

    @PostLoad
    @PostPersist
    private void markPersisted() {
        isNew = false;
    }
}
