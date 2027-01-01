package org.springy.som.modulith.regex.api;

import org.springy.som.modulith.regex.internal.RegexDocument;

public record RegexSubmission(long snapshotRevision, RegexDocument document) {
}
