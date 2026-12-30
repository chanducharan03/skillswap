package com.skillswap.exception;

import java.time.Instant;
import java.util.Map;

/**
 * Standard JSON error payload returned by {@link GlobalExceptionHandler}
 * and security entry points.
 */
public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> validationErrors
) {
    public static ErrorResponse of(int status, String error, String message, String path) {
        return new ErrorResponse(Instant.now(), status, error, message, path, null);
    }

    public static ErrorResponse withValidation(
            int status,
            String error,
            String message,
            String path,
            Map<String, String> validationErrors
    ) {
        return new ErrorResponse(Instant.now(), status, error, message, path, validationErrors);
    }
}
