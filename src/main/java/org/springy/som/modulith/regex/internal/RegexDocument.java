package org.springy.som.modulith.regex.internal;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Data
@Document("Regex")
public class RegexDocument {
    @Id
    @JsonIgnore
    private String id;
    private int schemaVersion;
    private int contractVersion;
    private String name;
    private String category;
    private String variant;
    private int revision;
    private String deployment;
    private String status;
    private String pattern;
    private List<String> flags = new ArrayList<>();
    private String method;
    private String inputScope;
    private String normalization;
    private List<String> contexts = new ArrayList<>();
    private List<CaptureFieldDocument> captureContract = new ArrayList<>();
    private List<Map<String, Object>> examples = new ArrayList<>();
    private List<Map<String, Object>> counterexamples = new ArrayList<>();
    private Map<String, Object> provenance = new LinkedHashMap<>();
}
