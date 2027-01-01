package org.springy.som.modulith.regex.internal;

import org.springframework.http.HttpStatus;
import org.springy.som.modulith.exception.ApiError;
import org.springy.som.modulith.exception.ConflictApiException;

@ApiError(status = HttpStatus.CONFLICT, title = "Regex conflict", code = "REGEX_CONFLICT")
public final class RegexConflictException extends ConflictApiException {
    public RegexConflictException(String message) {
        super(message);
    }
}
