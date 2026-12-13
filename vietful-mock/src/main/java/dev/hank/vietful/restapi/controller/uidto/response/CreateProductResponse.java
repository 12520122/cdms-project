package dev.hank.vietful.restapi.controller.uidto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record CreateProductResponse(boolean status, Integer productId, String sku, String partnerSKU,
                                    List<ProductError> errors) {

    public record ProductError(String code, String message) {}

    public static CreateProductResponse created(int id, String sku, String partnerSku) {
        return new CreateProductResponse(true, id, sku, partnerSku, null);
    }

    public static CreateProductResponse invalid() {
        var error = new ProductError("INVALID_PRODUCT", "Invalid Product");
        return new CreateProductResponse(false, null, null, null, List.of(error));
    }

    public static CreateProductResponse duplicate(String sku, String partnerSku) {
        var error = new ProductError("DUPLICATE", "partnerSKU already exists");
        return new CreateProductResponse(false, null, sku, partnerSku, List.of(error));
    }
}
