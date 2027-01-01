package org.springy.som.modulith.regex.internal;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document("RegexSnapshots")
public class RegexSnapshotDocument {
    @Id
    private String deployment;
    private long revision;
}
