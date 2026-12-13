package dev.hank.vietful.http;

import org.springframework.http.HttpStatus;

public final class ProductHttpStatus {
    public static final HttpStatus READ_SUCCESS = HttpStatus.OK;
    public static final HttpStatus CREATE_RESULT = HttpStatus.OK;
    public static final HttpStatus UPDATE_SUCCESS = HttpStatus.NO_CONTENT;
    public static final HttpStatus INVALID_REQUEST = HttpStatus.BAD_REQUEST;
    public static final HttpStatus MISSING_PRODUCT = HttpStatus.NOT_FOUND;

    private ProductHttpStatus() {}

    public static HttpStatus updateResult(boolean updated) {
        return updated ? UPDATE_SUCCESS : INVALID_REQUEST;
    }
}
