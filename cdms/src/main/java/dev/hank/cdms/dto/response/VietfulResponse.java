package dev.hank.cdms.dto.response;

import dev.hank.cdms.http.ProductHttpStatus;
import org.springframework.http.HttpStatusCode;

public record VietfulResponse(HttpStatusCode status, String transactionId, String body) {

    public boolean readSucceeded() {
        return status.isSameCodeAs(ProductHttpStatus.READ_SUCCESS);
    }
}
