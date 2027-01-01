package org.springy.som.modulith.regex.api;

import org.springy.som.modulith.regex.internal.CaptureFieldDocument;
import org.springy.som.modulith.regex.internal.RegexDocument;

import java.util.ArrayList;
import java.util.List;

public final class RegexMapper {
    private RegexMapper() {
    }

    public static RegexView toView(RegexDocument document) {
        return new RegexView(
                document.getSchemaVersion(),
                document.getContractVersion(),
                document.getName(),
                document.getCategory(),
                document.getVariant(),
                document.getRevision(),
                document.getDeployment(),
                document.getStatus(),
                document.getPattern(),
                document.getFlags(),
                document.getMethod(),
                document.getInputScope(),
                document.getNormalization(),
                document.getContexts(),
                captures(document.getCaptureContract()),
                document.getExamples(),
                document.getCounterexamples(),
                document.getProvenance());
    }

    public static RegexSnapshotView toSnapshotView(RegexSnapshot snapshot) {
        List<RegexView> documents = new ArrayList<>();
        for (RegexDocument document : snapshot.documents()) {
            documents.add(toView(document));
        }
        return new RegexSnapshotView(
                snapshot.deployment(),
                snapshot.schemaVersion(),
                snapshot.contractVersion(),
                snapshot.revision(),
                documents);
    }

    public static RegexSubmissionView toSubmissionView(RegexSubmission submission) {
        return new RegexSubmissionView(submission.snapshotRevision(), toView(submission.document()));
    }

    private static List<RegexView.CaptureView> captures(List<CaptureFieldDocument> fields) {
        if (fields == null) {
            return List.of();
        }
        List<RegexView.CaptureView> views = new ArrayList<>();
        for (CaptureFieldDocument field : fields) {
            views.add(new RegexView.CaptureView(field.getName(), field.getValueType(), field.isRequired()));
        }
        return views;
    }
}
