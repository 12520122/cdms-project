package dev.hank.cdms.client;

import dev.hank.cdms.core.enums.ProductOperation;
import dev.hank.cdms.dto.request.ProductCommand;
import dev.hank.cdms.dto.response.VietfulResponse;
import dev.hank.cdms.dto.response.WriteResult;
import dev.hank.cdms.http.ProductHttpStatus;
import java.nio.charset.StandardCharsets;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class VietfulClient {
    private static final String PRODUCTS = "/api/v1/Products";

    private final RestClient client;
    private final ObjectMapper mapper;

    public VietfulResponse fetchForVerification(String partnerSku) {
        return send(client.get().uri(PRODUCTS + "/{partnerSKU}", partnerSku));
    }

    public WriteResult write(ProductCommand command) {
        VietfulResponse response = sendWrite(command);
        String trace = response.transactionId();
        boolean create = command.operation() == ProductOperation.CREATE;
        return switch (ProductHttpStatus.classifyWrite(response.status(), create)) {
            case CHECK_CREATE_RESULT -> parseCreate(response, command.payload().getPartnerSKU());
            case ACCEPTED -> new WriteResult.Accepted(trace, command.productId());
            case REJECTED -> new WriteResult.Rejected(trace, response.status(), response.body());
            case UNKNOWN -> new WriteResult.Unknown(trace, command.operation() + " HTTP " + response.status().value());
        };
    }

    // A successful batch response can still contain a rejected product.
    private WriteResult parseCreate(VietfulResponse response, String partnerSku) {
        String trace = response.transactionId();
        JsonNode results;
        try {
            results = mapper.readTree(response.body());
        } catch (JacksonException ex) {
            return new WriteResult.Unknown(trace, "Invalid create JSON");
        }
        if (results == null || !results.isArray() || results.size() != 1
                || !results.get(0).path("status").isBoolean()) {
            return new WriteResult.Unknown(trace, "Invalid create response");
        }
        JsonNode result = results.get(0);
        if (!result.get("status").asBoolean()) {
            return new WriteResult.Rejected(trace, ProductHttpStatus.INVALID_REQUEST, result.path("errors").toString());
        }
        JsonNode id = result.path("productId");
        if (!id.isInt() || id.asInt() <= 0 || !partnerSku.equals(result.path("partnerSKU").asString(""))) {
            return new WriteResult.Unknown(trace, "Unconfirmed create identity");
        }
        return new WriteResult.Accepted(trace, id.asInt());
    }

    private VietfulResponse sendWrite(ProductCommand command) {
        Integer id = command.productId();
        return switch (command.operation()) {
            case CREATE -> send(client.post().uri(PRODUCTS)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(mapper.writeValueAsBytes(List.of(command.payload()))));
            case UPDATE -> send(client.put().uri(PRODUCTS + "/{id}", id)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(mapper.writeValueAsBytes(command.payload())));
        };
    }

    // Preserve the trace header and error body even on 4xx and 5xx responses.
    private VietfulResponse send(RestClient.RequestHeadersSpec<?> request) {
        return request.exchange((sent, response) -> new VietfulResponse(
                response.getStatusCode(),
                response.getHeaders().getFirst("X-TransactionId"),
                new String(response.getBody().readAllBytes(), StandardCharsets.UTF_8)));
    }
}
