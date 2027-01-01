package org.springy.som.modulith.regex.internal;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

final class RegexMetadata {
    private static final Set<String> FIELDS = Set.of(
            "name", "variant", "revision", "schema_version", "contract_version", "status", "category", "deployment",
            "pattern", "flags", "method", "input_scope", "normalization", "contexts", "capture_contract", "examples",
            "counterexamples", "provenance");
    private static final Set<String> CAPTURE_FIELDS = Set.of("name", "value_type", "required");
    private static final Pattern CAMEL_BOUNDARY = Pattern.compile("(.)([A-Z][a-z]+)");
    private static final Pattern CAMEL_ACRONYM = Pattern.compile("([a-z0-9])([A-Z])");

    private RegexMetadata() {
    }

    static RegexDocument parse(Map<String, Object> data) {
        if (data == null) {
            throw new InvalidRegexException("Regex metadata must be an object with text field names");
        }
        Map<String, Object> copy = new LinkedHashMap<>(data);
        copy.remove("_id");
        Map<String, Object> values = fields(copy);
        if (!values.keySet().equals(FIELDS)) {
            throw new InvalidRegexException("Invalid Regex document fields: missing " + quoted(missing(FIELDS, values.keySet())) + ", extra " + quoted(missing(values.keySet(), FIELDS)));
        }
        if (integer(values, "schema_version") != ExtractionCatalog.SCHEMA_VERSION || integer(values, "contract_version") != ExtractionCatalog.CONTRACT_VERSION) {
            throw new InvalidRegexException("Unsupported Regex schema or contract version");
        }
        ExtractionCatalog.Contract contract = ExtractionCatalog.get(text(values, "name"));
        if (contract == null || !text(values, "category").equals(contract.category())) {
            throw new InvalidRegexException("Unknown extraction contract or mismatched category");
        }
        List<CaptureFieldDocument> captures = captures(values.get("capture_contract"), contract);
        List<String> flags = listed(values, "flags", ExtractionCatalog.FLAGS);
        List<String> contexts = listed(values, "contexts", new LinkedHashSet<>(contract.contexts()));
        String method = text(values, "method");
        String scope = text(values, "input_scope");
        String normalization = text(values, "normalization");
        if (contexts.isEmpty() || !contract.methods().contains(method) || !acceptsInput(contract, scope, normalization)) {
            throw new InvalidRegexException("Unsupported matching options for extraction contract " + contract.name());
        }
        int revision = integer(values, "revision");
        String status = text(values, "status");
        String pattern = text(values, "pattern");
        if (revision < 1 || !ExtractionCatalog.STATUSES.contains(status) || pattern.codePointCount(0, pattern.length()) > ExtractionCatalog.MAX_PATTERN_LENGTH) {
            throw new InvalidRegexException("Invalid Regex revision, status, or pattern length");
        }
        if (!(values.get("provenance") instanceof Map<?, ?> provenance)) {
            throw new InvalidRegexException("Regex provenance must be an object");
        }
        RegexDocument document = new RegexDocument();
        document.setSchemaVersion(ExtractionCatalog.SCHEMA_VERSION);
        document.setContractVersion(ExtractionCatalog.CONTRACT_VERSION);
        document.setName(contract.name());
        document.setCategory(contract.category());
        document.setVariant(text(values, "variant"));
        document.setRevision(revision);
        document.setDeployment(text(values, "deployment"));
        document.setStatus(status);
        document.setPattern(pattern);
        document.setFlags(new ArrayList<>(flags));
        document.setMethod(method);
        document.setInputScope(scope);
        document.setNormalization(normalization);
        document.setContexts(new ArrayList<>(contexts));
        document.setCaptureContract(captures);
        document.setExamples(examples(values, "examples"));
        document.setCounterexamples(examples(values, "counterexamples"));
        document.setProvenance(copyMap(provenance));
        return document;
    }

    private static Map<String, Object> fields(Map<String, Object> data) {
        Map<String, Object> normalized = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : data.entrySet()) {
            if (entry.getKey() == null) {
                throw new InvalidRegexException("Regex metadata must be an object with text field names");
            }
            String snake = camelToSnake(entry.getKey());
            if (normalized.containsKey(snake)) {
                throw new InvalidRegexException("Regex metadata contains duplicate normalized fields");
            }
            normalized.put(snake, entry.getValue());
        }
        return normalized;
    }

    private static String camelToSnake(String key) {
        String spaced = CAMEL_BOUNDARY.matcher(key).replaceAll("$1_$2");
        return CAMEL_ACRONYM.matcher(spaced).replaceAll("$1_$2").toLowerCase();
    }

    private static String text(Map<String, Object> values, String key) {
        Object value = values.get(key);
        if (!(value instanceof String text) || text.strip().isEmpty()) {
            throw new InvalidRegexException("Regex " + key + " must be nonblank text");
        }
        return text;
    }

    private static int integer(Map<String, Object> values, String key) {
        Object value = values.get(key);
        if (value instanceof Integer number) {
            return number;
        }
        if (value instanceof Long number && number >= Integer.MIN_VALUE && number <= Integer.MAX_VALUE) {
            return number.intValue();
        }
        throw new InvalidRegexException("Regex " + key + " must be an integer");
    }

    private static List<String> listed(Map<String, Object> values, String key, Collection<String> allowed) {
        Object raw = values.get(key);
        if (!(raw instanceof List<?> entries)) {
            throw new InvalidRegexException("Invalid Regex " + key);
        }
        Set<String> seen = new LinkedHashSet<>();
        List<String> result = new ArrayList<>();
        for (Object entry : entries) {
            if (!(entry instanceof String text) || !allowed.contains(text) || !seen.add(text)) {
                throw new InvalidRegexException("Invalid Regex " + key);
            }
            result.add(text);
        }
        return result;
    }

    private static boolean acceptsInput(ExtractionCatalog.Contract contract, String scope, String normalization) {
        for (ExtractionCatalog.InputPair input : contract.inputs()) {
            if (input.scope().equals(scope) && input.normalization().equals(normalization)) {
                return true;
            }
        }
        return false;
    }

    private static List<CaptureFieldDocument> captures(Object raw, ExtractionCatalog.Contract contract) {
        if (!(raw instanceof List<?> entries)) {
            throw new InvalidRegexException("Regex capture_contract must be an array");
        }
        List<CaptureFieldDocument> captures = new ArrayList<>();
        for (Object entry : entries) {
            if (!(entry instanceof Map<?, ?> map)) {
                throw new InvalidRegexException("Invalid Regex capture field");
            }
            Map<String, Object> fields = fields(stringKeys(map));
            if (!fields.keySet().equals(CAPTURE_FIELDS) || !(fields.get("required") instanceof Boolean required)) {
                throw new InvalidRegexException("Invalid Regex capture field");
            }
            CaptureFieldDocument capture = new CaptureFieldDocument();
            capture.setName(text(fields, "name"));
            capture.setValueType(text(fields, "value_type"));
            capture.setRequired(required);
            captures.add(capture);
        }
        if (!captures.equals(contract.captures())) {
            throw new InvalidRegexException("Regex capture fields do not match extraction contract " + contract.name());
        }
        return captures;
    }

    private static List<Map<String, Object>> examples(Map<String, Object> values, String key) {
        Object raw = values.get(key);
        if (!(raw instanceof List<?> entries)) {
            throw new InvalidRegexException("Regex " + key + " must be an array of objects");
        }
        List<Map<String, Object>> examples = new ArrayList<>();
        for (Object entry : entries) {
            if (!(entry instanceof Map<?, ?> map)) {
                throw new InvalidRegexException("Regex " + key + " must be an array of objects");
            }
            examples.add(copyMap(map));
        }
        return examples;
    }

    private static Map<String, Object> stringKeys(Map<?, ?> map) {
        Map<String, Object> copy = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (!(entry.getKey() instanceof String key)) {
                throw new InvalidRegexException("Regex metadata must be an object with text field names");
            }
            copy.put(key, entry.getValue());
        }
        return copy;
    }

    private static Map<String, Object> copyMap(Map<?, ?> map) {
        return stringKeys(map);
    }

    private static List<String> missing(Set<String> expected, Set<String> actual) {
        TreeSet<String> names = new TreeSet<>(expected);
        names.removeAll(actual);
        return List.copyOf(names);
    }

    private static String quoted(List<String> names) {
        if (names.isEmpty()) {
            return "[]";
        }
        StringBuilder builder = new StringBuilder("[");
        for (int index = 0; index < names.size(); index++) {
            if (index > 0) {
                builder.append(", ");
            }
            builder.append('\'').append(names.get(index)).append('\'');
        }
        return builder.append(']').toString();
    }
}
