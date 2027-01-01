package org.springy.som.modulith.regex.api;

import org.springy.som.modulith.regex.internal.RegexDocument;

import java.util.List;

public record RegexSnapshot(
        String deployment,
        int schemaVersion,
        int contractVersion,
        long revision,
        List<RegexDocument> documents) {
}
