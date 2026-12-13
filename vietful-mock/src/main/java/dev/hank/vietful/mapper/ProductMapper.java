package dev.hank.vietful.mapper;

import dev.hank.vietful.entity.ProductEntity;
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

    public static ObjectNode toJson(ProductEntity product) {
        ObjectNode data = JsonNodeFactory.instance.objectNode();
        data.setAll((ObjectNode) product.getAdditionalFields());
        data.put("productId", product.getId());
        data.put("partnerSKU", product.getPartnerSku());
        if (product.getSku() != null) {
            data.put("sku", product.getSku());
        }
        if (product.getProductName() != null) {
            data.put("productName", product.getProductName());
        }
        if (product.getUnitCode() != null) {
            data.put("unitCode", product.getUnitCode());
        }
        if (product.getUnitName() != null) {
            data.put("unitName", product.getUnitName());
        }
        if (product.getActive() != null) {
            data.put("isActive", product.getActive());
        }
        if (product.getCategories() != null) {
            data.set("categories", product.getCategories());
        }
        if (product.getProductUnits() != null) {
            data.set("productUnits", product.getProductUnits());
        }
        return data;
    }
}
