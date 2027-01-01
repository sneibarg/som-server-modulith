package org.springy.som.modulith.regex.api;

import java.util.List;
import java.util.Map;

public record RegexView(
        int schemaVersion,
        int contractVersion,
        String name,
        String category,
        String variant,
        int revision,
        String deployment,
        String status,
        String pattern,
        List<String> flags,
        String method,
        String inputScope,
        String normalization,
        List<String> contexts,
        List<CaptureView> captureContract,
        List<Map<String, Object>> examples,
        List<Map<String, Object>> counterexamples,
        Map<String, Object> provenance) {

    public record CaptureView(String name, String valueType, boolean required) {
    }
}
