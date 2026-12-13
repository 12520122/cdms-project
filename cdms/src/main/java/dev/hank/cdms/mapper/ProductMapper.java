package dev.hank.cdms.mapper;

import dev.hank.cdms.entity.ProductEntity;
import java.util.Set;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

public final class ProductMapper {
    private static final Set<String> COLUMNS = Set.of(
            "productId", "partnerSKU", "sku", "productName", "unitCode",
            "unitName", "isActive", "categories", "productUnits");

    private ProductMapper() {}

    public static void apply(ProductEntity product, JsonNode data) {
        product.setPartnerSku(data.path("partnerSKU").asString(null));
        product.setSku(data.path("sku").asString(null));
        product.setProductName(data.path("productName").asString(null));
        product.setUnitCode(data.path("unitCode").asString(null));
        product.setUnitName(data.path("unitName").asString(null));
        product.setActive(data.hasNonNull("isActive") ? data.get("isActive").asBoolean() : null);
        product.setCategories(data.get("categories"));
        product.setProductUnits(data.get("productUnits"));

        // Keep explicit nulls distinct from omitted properties when rebuilding the response.
        ObjectNode extra = JsonNodeFactory.instance.objectNode();
        for (String key : data.propertyNames()) {
            if (!COLUMNS.contains(key) || data.get(key).isNull()) {
                extra.set(key, data.get(key));
            }
        }
        product.setAdditionalFields(extra);
    }
}
