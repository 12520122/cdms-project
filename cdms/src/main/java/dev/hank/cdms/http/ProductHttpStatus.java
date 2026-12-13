package dev.hank.cdms.http;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

public final class ProductHttpStatus {
    public static final HttpStatus READ_SUCCESS = HttpStatus.OK;
    public static final HttpStatus CREATE_RESULT = HttpStatus.OK;
    public static final HttpStatus UPDATE_SUCCESS = HttpStatus.NO_CONTENT;
    public static final HttpStatus INVALID_REQUEST = HttpStatus.BAD_REQUEST;

    private ProductHttpStatus() {}

    public enum WriteOutcome {
        CHECK_CREATE_RESULT, ACCEPTED, REJECTED, UNKNOWN
    }

    // CDMS treats HTTP 408 as ambiguous because the write may have reached the partner.
    public static WriteOutcome classifyWrite(HttpStatusCode status, boolean create) {
        if (status.is4xxClientError() && !status.isSameCodeAs(HttpStatus.REQUEST_TIMEOUT)) {
            return WriteOutcome.REJECTED;
        }
        if (create) {
            return status.isSameCodeAs(CREATE_RESULT) ? WriteOutcome.CHECK_CREATE_RESULT : WriteOutcome.UNKNOWN;
        }
        if (status.isSameCodeAs(UPDATE_SUCCESS) || status.isSameCodeAs(HttpStatus.OK)) {
            return WriteOutcome.ACCEPTED;
        }
        return WriteOutcome.UNKNOWN;
    }
}
