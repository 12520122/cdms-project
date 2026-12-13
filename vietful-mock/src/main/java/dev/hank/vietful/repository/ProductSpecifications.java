package dev.hank.vietful.repository;

import dev.hank.vietful.entity.ProductEntity;
import dev.hank.vietful.restapi.controller.uidto.request.ProductSearchRequest;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class ProductSpecifications {
    private ProductSpecifications() {}

    public static Specification<ProductEntity> matching(ProductSearchRequest filter) {
        return (root, query, cb) -> {
            var conditions = new ArrayList<Predicate>();
            if (!filter.keyword().isEmpty()) {
                var name = cb.coalesce(root.<String>get("productName"), "");
                var text = cb.concat(cb.concat(root.get("sku"), " "), name);
                conditions.add(cb.gt(cb.locate(cb.lower(text), filter.keyword().toLowerCase(Locale.ROOT)), 0));
            }
            if (!filter.partnerSkus().isEmpty()) {
                conditions.add(root.get("partnerSku").in((Object[]) filter.partnerSkus().split(",")));
            }
            if (!filter.skus().isEmpty()) {
                conditions.add(root.get("sku").in((Object[]) filter.skus().split(",")));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }
}
