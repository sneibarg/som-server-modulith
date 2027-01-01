package org.springy.som.modulith.regex.internal;

import org.springy.som.modulith.exception.BaseApiExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = RegexController.class)
public class RegexApiExceptionHandler extends BaseApiExceptionHandler {
}
