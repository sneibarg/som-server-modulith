package org.springy.som.modulith.regex.api;

import org.springy.som.modulith.regex.internal.RegexDocument;

import java.util.Map;

public interface RegexApi {
    RegexSnapshot load(String deployment);

    RegexSubmission submit(String idempotencyKey, String expectedRevision, Map<String, Object> body);
}
