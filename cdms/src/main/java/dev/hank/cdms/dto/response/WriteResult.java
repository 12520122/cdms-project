package dev.hank.cdms.dto.response;

import org.springframework.http.HttpStatusCode;

public sealed interface WriteResult {
    String transactionId();

    record Accepted(String transactionId, int productId) implements WriteResult {}
    record Rejected(String transactionId, HttpStatusCode code, String error) implements WriteResult {}
    record Unknown(String transactionId, String reason) implements WriteResult {}
}
