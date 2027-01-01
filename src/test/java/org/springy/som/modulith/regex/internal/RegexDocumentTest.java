package org.springy.som.modulith.regex.internal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springy.som.modulith.regex.api.RegexMapper;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RegexDocumentTest {
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void jsonMatchesTheRegexCollectionDocument() throws Exception {
        Map<String, Object> example = new LinkedHashMap<>();
        example.put("input", "You receive 12 points.");
        example.put("amount", 12);
        RegexDocument document = RegexMetadata.parse(RegexMetadataTest.document("experience", Map.of("examples", java.util.List.of(example), "flags", java.util.List.of("IGNORECASE"))));
        document.setId("mongo-id");

        JsonNode json = objectMapper.readTree(objectMapper.writeValueAsString(document));
        JsonNode view = objectMapper.readTree(objectMapper.writeValueAsString(RegexMapper.toView(document)));

        assertThat(view).isEqualTo(json);
        assertThat(json.has("id")).isFalse();
        assertThat(json.get("captureContract").get(0).get("valueType").asText()).isEqualTo("integer");
        assertThat(json.get("captureContract").get(0).get("required").asBoolean()).isTrue();
        assertThat(json.get("examples").get(0).get("amount").asInt()).isEqualTo(12);
        assertThat(json.get("flags").get(0).asText()).isEqualTo("IGNORECASE");
    }
}
