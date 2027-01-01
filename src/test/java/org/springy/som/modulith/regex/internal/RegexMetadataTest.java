package org.springy.som.modulith.regex.internal;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegexMetadataTest {
    @Test
    void catalogMatchesTheVersionOneExtractionContracts() {
        assertThat(ExtractionCatalog.size()).isEqualTo(83);
        assertThat(names(true)).contains("prompt", "command_name", "exit_header", "consider_protected");
        assertThat(names(true)).doesNotContain("experience", "provision_bought");
        assertThat(requiredNames()).containsExactlyInAnyOrder("prompt", "command_name", "exit_header");
        assertThat(ExtractionCatalog.contractsFor("trade", "buy")).extracting(ExtractionCatalog.Contract::name).contains("provision_bought");
        assertThat(ExtractionCatalog.contractsFor("trade", "list")).extracting(ExtractionCatalog.Contract::name).doesNotContain("provision_bought");
        assertThat(ExtractionCatalog.contractsFor("inventory", "identify")).extracting(ExtractionCatalog.Contract::name).containsExactly("provision_identify");

        ExtractionCatalog.Contract skills = ExtractionCatalog.get("practice_skill_row");
        assertThat(skills.methods()).containsExactly("finditer");
        assertThat(skills.inputs()).containsExactly(new ExtractionCatalog.InputPair("line", "preserve"));
        assertThat(skills.captures()).extracting(CaptureFieldDocument::getName).containsExactly("name", "percent");
        assertThat(skills.captures().get(1).getValueType()).isEqualTo("integer");
    }

    @Test
    void parsePreservesThePatternFlagsAndCaptureContract() {
        RegexDocument document = RegexMetadata.parse(document("experience", Map.of("pattern", "You receive (?P<amount>[+-]?\\d+) points\\.", "flags", List.of("IGNORECASE"))));

        assertThat(document.getPattern()).isEqualTo("You receive (?P<amount>[+-]?\\d+) points\\.");
        assertThat(document.getFlags()).containsExactly("IGNORECASE");
        assertThat(document.getCaptureContract()).containsExactlyElementsOf(ExtractionCatalog.get("experience").captures());
    }

    @Test
    void repeatedRowsPreserveSpacingAndFrameRulesAllowFrameInput() {
        RegexDocument skills = RegexMetadata.parse(document("practice_skill_row", Map.of()));
        assertThat(skills.getMethod()).isEqualTo("finditer");
        assertThat(skills.getInputScope()).isEqualTo("line");
        assertThat(skills.getNormalization()).isEqualTo("preserve");

        RegexDocument refusal = RegexMetadata.parse(document("refusal", Map.of("inputScope", "frame", "normalization", "preserve")));
        assertThat(refusal.getInputScope()).isEqualTo("frame");
        assertThat(refusal.getNormalization()).isEqualTo("preserve");
    }

    @Test
    void invalidMetadataCannotExpandAContract() {
        List<Map<String, Object>> changes = List.of(
                Map.of("schemaVersion", 2),
                Map.of("contractVersion", true),
                Map.of("name", "command_to_send"),
                Map.of("category", "speech"),
                Map.of("contexts", List.of("login")),
                Map.of("contexts", List.of()),
                Map.of("method", "finditer"),
                Map.of("flags", List.of("DEBUG")),
                Map.of("flags", List.of("ASCII", "ASCII")),
                Map.of("inputScope", "frame", "normalization", "preserve"),
                Map.of("captureContract", List.of(capture("amount", "text", true))),
                Map.of("captureContract", List.of(capture("amount", "integer", false))),
                Map.of("action", "look"),
                Map.of("schema_version", 1),
                Map.of("pattern", "a".repeat(4097)));
        for (Map<String, Object> change : changes) {
            assertThatThrownBy(() -> RegexMetadata.parse(document("experience", change)))
                    .as(change.toString())
                    .isInstanceOf(InvalidRegexException.class);
        }
    }

    @Test
    void metadataValidationLeavesPatternCompilationToTheCaller() {
        RegexDocument document = RegexMetadata.parse(document("prompt", Map.of("status", "candidate", "pattern", "[")));

        assertThat(document.getPattern()).isEqualTo("[");
        assertThat(document.getStatus()).isEqualTo("candidate");
    }

    @Test
    void duplicateNormalizedFieldsAreRejected() {
        Map<String, Object> body = document("experience", Map.of());
        body.put("schema_version", 1);

        assertThatThrownBy(() -> RegexMetadata.parse(body))
                .isInstanceOf(InvalidRegexException.class)
                .hasMessage("Regex metadata contains duplicate normalized fields");
    }

    private static List<String> names(boolean releaseOnly) {
        List<String> names = new ArrayList<>();
        for (ExtractionCatalog.Contract contract : ExtractionCatalog.contractsFor("framing", null)) {
            if (contract.releaseOnly() == releaseOnly) {
                names.add(contract.name());
            }
        }
        for (String name : List.of("command_name", "exit_header", "consider_protected", "experience", "provision_bought")) {
            ExtractionCatalog.Contract contract = ExtractionCatalog.get(name);
            if (contract.releaseOnly() == releaseOnly) {
                names.add(name);
            }
        }
        return names;
    }

    private static List<String> requiredNames() {
        List<String> names = new ArrayList<>();
        for (String name : List.of("prompt", "command_name", "exit_header", "experience", "pager")) {
            if (ExtractionCatalog.get(name).requiredAtLogin()) {
                names.add(name);
            }
        }
        return names;
    }

    private static Map<String, Object> capture(String name, String valueType, boolean required) {
        Map<String, Object> capture = new LinkedHashMap<>();
        capture.put("name", name);
        capture.put("valueType", valueType);
        capture.put("required", required);
        return capture;
    }

    static Map<String, Object> document(String name, Map<String, Object> changes) {
        ExtractionCatalog.Contract contract = ExtractionCatalog.get(name);
        ExtractionCatalog.InputPair input = contract.inputs().get(0);
        List<Map<String, Object>> captures = new ArrayList<>();
        for (CaptureFieldDocument field : contract.captures()) {
            captures.add(capture(field.getName(), field.getValueType(), field.isRequired()));
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("variant", "default");
        body.put("revision", 1);
        body.put("schemaVersion", 1);
        body.put("contractVersion", 1);
        body.put("category", contract.category());
        body.put("status", "active");
        body.put("deployment", "test-world");
        body.put("pattern", "test");
        body.put("flags", new ArrayList<String>());
        body.put("method", contract.methods().get(0));
        body.put("inputScope", input.scope());
        body.put("normalization", input.normalization());
        body.put("contexts", new ArrayList<>(contract.contexts()));
        body.put("captureContract", captures);
        body.put("examples", new ArrayList<Map<String, Object>>());
        body.put("counterexamples", new ArrayList<Map<String, Object>>());
        body.put("provenance", new LinkedHashMap<String, Object>());
        body.putAll(changes);
        return body;
    }
}
