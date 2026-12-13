package dev.hank.vietful.restapi.controller.uidto.request;

import com.fasterxml.jackson.annotation.JsonCreator;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.groups.Default;
import lombok.Getter;
import tools.jackson.databind.JsonNode;

@Getter
public class ProductSaveRequest {

    // Update identifies an existing row by ID and partnerSKU. Create requires all product fields.
    public interface Create extends Default {}

    private final JsonNode payload;

    @NotBlank
    private final String partnerSKU;

    @NotBlank(groups = Create.class)
    private final String sku;

    @NotBlank(groups = Create.class)
    private final String productName;

    @NotBlank(groups = Create.class)
    private final String unitCode;

    @NotBlank(groups = Create.class)
    private final String unitName;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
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

    @AssertTrue(groups = Create.class)
    public boolean isValidStructure() {
        return payload.isObject() && !payload.has("productId")
                && payload.path("categories").isArray() && payload.path("productUnits").isArray();
    }
}
