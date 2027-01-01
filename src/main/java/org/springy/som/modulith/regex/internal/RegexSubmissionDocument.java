package org.springy.som.modulith.regex.internal;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document("RegexSubmissions")
public class RegexSubmissionDocument {
    @Id
    private String id;
    private String deployment;
    private String idempotencyKey;
    private String requestHash;
    private long snapshotRevision;
    private String outcomeJson;
}
