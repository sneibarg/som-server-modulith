package org.springy.som.modulith.regex.api;

import java.util.List;

public record RegexSnapshotView(
        String deployment,
        int schemaVersion,
        int contractVersion,
        long revision,
        List<RegexView> documents) {
}
