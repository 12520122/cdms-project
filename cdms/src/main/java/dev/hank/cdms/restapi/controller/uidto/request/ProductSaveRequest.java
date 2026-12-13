package dev.hank.cdms.restapi.controller.uidto.request;

import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import tools.jackson.databind.JsonNode;

/** Validate the common fields while retaining optional Vietful properties for replay. */
@Getter
public final class ProductSaveRequest {

    @JsonValue
    private final JsonNode payload;

    @NotBlank(message = "INVALID_partnerSKU")
    private final String partnerSKU;

    @NotBlank(message = "INVALID_sku")
    private final String sku;

    @NotBlank(message = "INVALID_productName")
    private final String productName;

    @NotBlank(message = "INVALID_unitCode")
    private final String unitCode;

    @NotBlank(message = "INVALID_unitName")
    private final String unitName;

    public ProductSaveRequest(JsonNode payload) {
        this.payload = payload;
        this.partnerSKU = text("partnerSKU");
        this.sku = text("sku");
        this.productName = text("productName");
        this.unitCode = text("unitCode");
        this.unitName = text("unitName");
    }

    private String text(String field) {
        JsonNode value = payload.path(field);
        return value.isString() ? value.asString() : null;
    }

    @AssertTrue(message = "INVALID_REQUEST")
    public boolean isValidStructure() {
        return payload.isObject() && !payload.has("productId") && !payload.has("isActive")
                && payload.path("categories").isArray() && payload.path("productUnits").isArray();
    }
}
