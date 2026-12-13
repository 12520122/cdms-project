package dev.hank.cdms.restapi.controller.uidto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

public record VietfulWebhook(
        @NotNull UUID eventId,
        @NotNull @Pattern(regexp = "CREATE|UPDATE|DEACTIVATE") String eventType,
        @NotNull JsonNode product) {

    @AssertTrue
    public boolean isValidProduct() {
        return product != null && product.path("productId").isInt()
                && product.get("productId").asInt() > 0
                && product.path("partnerSKU").isString()
                && !product.get("partnerSKU").asString().isBlank()
                && (!"DEACTIVATE".equals(eventType) 
                    || (product.path("isActive").isBoolean() && !product.get("isActive").asBoolean()));
    }
}
