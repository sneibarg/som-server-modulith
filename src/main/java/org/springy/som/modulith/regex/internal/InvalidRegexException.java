package org.springy.som.modulith.regex.internal;

import org.springframework.http.HttpStatus;
import org.springy.som.modulith.exception.ApiError;
import org.springy.som.modulith.exception.InvalidRequestApiException;

@ApiError(status = HttpStatus.BAD_REQUEST, title = "Invalid regex", code = "INVALID_REGEX")
public final class InvalidRegexException extends InvalidRequestApiException {
    public InvalidRegexException(String message) {
        super(message);
    }
}
