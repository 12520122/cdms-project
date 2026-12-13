package dev.hank.cdms.restapi.exception;

import java.util.Map;

import dev.hank.cdms.http.ProductHttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> validationError(MethodArgumentNotValidException exception) {
        var errors = exception.getBindingResult().getFieldErrors();
        String status = errors.size() == 1 ? errors.getFirst().getDefaultMessage() : "INVALID_REQUEST";
        return ResponseEntity.status(ProductHttpStatus.INVALID_REQUEST).body(Map.of("status", status));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MissingRequestHeaderException.class,
            HandlerMethodValidationException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Map<String, String>> invalidRequest() {
        return ResponseEntity.status(ProductHttpStatus.INVALID_REQUEST).body(Map.of("status", "INVALID_REQUEST"));
    }
}
