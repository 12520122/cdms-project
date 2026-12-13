package dev.hank.vietful.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.domain.Persistable;
import tools.jackson.databind.JsonNode;

@Entity
@DynamicUpdate
@Table(name = "mock_products")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProductEntity implements Persistable<Integer> {

    @Id
    @Column(name = "product_id")
    private Integer id;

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

    public ProductEntity(int id) {
        this.id = id;
    }

    // IDs are assigned before insert. Spring Data must persist new instances, never merge them.
    @Transient
    private boolean isNew = true;

    @PostLoad
    @PostPersist
    private void markPersisted() {
        isNew = false;
    }
}
