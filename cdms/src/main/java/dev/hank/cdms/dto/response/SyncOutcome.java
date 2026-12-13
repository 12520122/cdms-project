package dev.hank.cdms.dto.response;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

/** CDMS response to the caller after a write or a recovery attempt. */
public record SyncOutcome(String status, HttpStatusCode httpStatus) {
    public static final SyncOutcome COMPLETED = new SyncOutcome("COMPLETED", HttpStatus.OK);
    public static final SyncOutcome RECONCILED = new SyncOutcome("RECONCILED", HttpStatus.OK);
    public static final SyncOutcome UNKNOWN_TIMEOUT = new SyncOutcome("UNKNOWN_TIMEOUT", HttpStatus.ACCEPTED);
    public static final SyncOutcome MANUAL_REVIEW = new SyncOutcome("MANUAL_REVIEW", HttpStatus.CONFLICT);

    public static SyncOutcome failed(HttpStatusCode rejection) {
        return new SyncOutcome("FAILED", rejection);
    }
}
