package dev.hank.cdms.restapi.controller.uidto.response;

import dev.hank.cdms.dto.response.SyncOutcome;
import dev.hank.cdms.http.ProductHttpStatus;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;

public record ProductResponse(HttpStatusCode code, JsonNode body) {

    public static ProductResponse badRequest(String reason) {
        return message(ProductHttpStatus.INVALID_REQUEST, reason);
    }

    public static ProductResponse conflict(String reason) {
        return message(HttpStatus.CONFLICT, reason);
    }

    private static ProductResponse message(HttpStatusCode code, String status) {
        return new ProductResponse(code, JsonNodeFactory.instance.objectNode().put("status", status));
    }

    public static ProductResponse sync(long requestId, SyncOutcome outcome, JsonNode product) {
        var body = JsonNodeFactory.instance.objectNode()
                .put("requestId", requestId)
                .put("status", outcome.status());
        if (product != null) {
            body.set("product", product);
        }
        return new ProductResponse(outcome.httpStatus(), body);
    }
}
