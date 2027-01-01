package org.springy.som.modulith.regex.internal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springy.som.modulith.regex.api.RegexSnapshot;
import org.springy.som.modulith.regex.api.RegexSubmission;
import org.springframework.dao.DataAccessResourceFailureException;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegexServiceTest {
    @Mock
    private RegexRepository regexRepository;
    @Mock
    private RegexSnapshotRepository snapshotRepository;
    @Mock
    private RegexSubmissionRepository submissionRepository;

    private RegexService regexService;

    @BeforeEach
    void setUp() {
        regexService = new RegexService(regexRepository, snapshotRepository, submissionRepository);
    }

    @Test
    void load_returnsTheActiveDocumentsForThatDeployment() {
        RegexDocument experience = stored("experience", "default", 1);
        RegexDocument peer = stored("peer", "default", 1);
        RegexDocument otherVersion = stored("prompt", "default", 1);
        otherVersion.setSchemaVersion(2);
        when(snapshotRepository.findById("test-world")).thenReturn(Optional.of(snapshot(4)));
        when(regexRepository.findAllByDeploymentAndStatus("test-world", "active")).thenReturn(List.of(peer, otherVersion, experience));

        RegexSnapshot snapshot = regexService.load("test-world");

        assertThat(snapshot.revision()).isEqualTo(4);
        assertThat(snapshot.schemaVersion()).isEqualTo(1);
        assertThat(snapshot.contractVersion()).isEqualTo(1);
        assertThat(snapshot.documents()).extracting(RegexDocument::getName).containsExactly("experience", "peer");
    }

    @Test
    void load_missingDeploymentIsAnEmptyRevision() {
        when(snapshotRepository.findById("test-world")).thenReturn(Optional.empty());
        when(regexRepository.findAllByDeploymentAndStatus("test-world", "active")).thenReturn(List.of());

        RegexSnapshot snapshot = regexService.load("test-world");

        assertThat(snapshot.revision()).isZero();
        assertThat(snapshot.documents()).isEmpty();
    }

    @Test
    void load_blankDeployment_throwsInvalid() {
        assertThatThrownBy(() -> regexService.load(" "))
                .isInstanceOf(InvalidRegexException.class)
                .hasMessage("Regex deployment must be nonblank text");
        verifyNoInteractions(regexRepository, snapshotRepository, submissionRepository);
    }

    @Test
    void load_databaseFailure_throwsPersistence() {
        when(snapshotRepository.findById("test-world")).thenThrow(new DataAccessResourceFailureException("db down"));

        assertThatThrownBy(() -> regexService.load("test-world"))
                .isInstanceOf(RegexPersistenceException.class)
                .hasMessage("Failed to load regex");
    }

    @Test
    void submit_publishesAnActiveVariantAndRetiresThePreviousOne() {
        RegexDocument previous = RegexMetadata.parse(RegexMetadataTest.document("experience", Map.of()));
        previous.setId("previous");
        when(submissionRepository.findFirstByDeploymentAndIdempotencyKey("test-world", "key-1")).thenReturn(Optional.empty());
        when(snapshotRepository.findById("test-world")).thenReturn(Optional.of(snapshot(2)));
        when(regexRepository.findAllByDeploymentAndNameAndVariant("test-world", "experience", "default")).thenReturn(List.of(previous));
        when(regexRepository.save(any(RegexDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(snapshotRepository.save(any(RegexSnapshotDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(submissionRepository.save(any(RegexSubmissionDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));
        Map<String, Object> body = RegexMetadataTest.document("experience", Map.of("revision", 2));

        RegexSubmission submission = regexService.submit("key-1", "2", body);

        assertThat(previous.getStatus()).isEqualTo("retired");
        assertThat(submission.snapshotRevision()).isEqualTo(3);
        assertThat(submission.document().getRevision()).isEqualTo(2);
        assertThat(submission.document().getStatus()).isEqualTo("active");
    }

    @Test
    void submit_candidateDoesNotChangeTheSnapshot() {
        when(submissionRepository.findFirstByDeploymentAndIdempotencyKey("test-world", "key-1")).thenReturn(Optional.empty());
        when(snapshotRepository.findById("test-world")).thenReturn(Optional.of(snapshot(2)));
        when(regexRepository.findAllByDeploymentAndNameAndVariant("test-world", "experience", "default")).thenReturn(List.of());
        when(regexRepository.save(any(RegexDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(submissionRepository.save(any(RegexSubmissionDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RegexSubmission submission = regexService.submit("key-1", "2", RegexMetadataTest.document("experience", Map.of("status", "candidate")));

        assertThat(submission.snapshotRevision()).isEqualTo(2);
        assertThat(submission.document().getStatus()).isEqualTo("candidate");
        verify(snapshotRepository, never()).save(any());
    }

    @Test
    void submit_staleRevision_throwsConflict() {
        when(submissionRepository.findFirstByDeploymentAndIdempotencyKey("test-world", "key-1")).thenReturn(Optional.empty());
        when(snapshotRepository.findById("test-world")).thenReturn(Optional.of(snapshot(2)));

        assertThatThrownBy(() -> regexService.submit("key-1", "1", RegexMetadataTest.document("experience", Map.of())))
                .isInstanceOf(RegexConflictException.class)
                .hasMessage("snapshot revision does not match");
        verify(regexRepository, never()).save(any());
    }

    @Test
    void submit_replaysTheSameKeyWithoutWritingAgain() {
        AtomicReference<RegexSubmissionDocument> saved = new AtomicReference<>();
        when(submissionRepository.findFirstByDeploymentAndIdempotencyKey("test-world", "key-1")).thenAnswer(invocation -> Optional.ofNullable(saved.get()));
        when(snapshotRepository.findById("test-world")).thenReturn(Optional.empty());
        when(regexRepository.findAllByDeploymentAndNameAndVariant("test-world", "experience", "default")).thenReturn(List.of());
        when(regexRepository.save(any(RegexDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(snapshotRepository.save(any(RegexSnapshotDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(submissionRepository.save(any(RegexSubmissionDocument.class))).thenAnswer(invocation -> {
            saved.set(invocation.getArgument(0));
            return invocation.getArgument(0);
        });
        Map<String, Object> body = RegexMetadataTest.document("experience", Map.of());

        RegexSubmission first = regexService.submit("key-1", "0", body);
        RegexSubmission second = regexService.submit("key-1", "0", body);

        assertThat(first.snapshotRevision()).isEqualTo(1);
        assertThat(second.snapshotRevision()).isEqualTo(1);
        assertThat(second.document().getName()).isEqualTo("experience");
        verify(regexRepository).save(any(RegexDocument.class));
    }

    @Test
    void submit_reusedKeyWithADifferentBody_throwsConflict() {
        AtomicReference<RegexSubmissionDocument> saved = new AtomicReference<>();
        when(submissionRepository.findFirstByDeploymentAndIdempotencyKey("test-world", "key-1")).thenAnswer(invocation -> Optional.ofNullable(saved.get()));
        when(snapshotRepository.findById("test-world")).thenReturn(Optional.empty());
        when(regexRepository.findAllByDeploymentAndNameAndVariant("test-world", "experience", "default")).thenReturn(List.of());
        when(regexRepository.save(any(RegexDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(snapshotRepository.save(any(RegexSnapshotDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(submissionRepository.save(any(RegexSubmissionDocument.class))).thenAnswer(invocation -> {
            saved.set(invocation.getArgument(0));
            return invocation.getArgument(0);
        });

        regexService.submit("key-1", "0", RegexMetadataTest.document("experience", Map.of()));

        assertThatThrownBy(() -> regexService.submit("key-1", "0", RegexMetadataTest.document("experience", Map.of("pattern", "other"))))
                .isInstanceOf(RegexConflictException.class)
                .hasMessage("Idempotency key was already used");
    }

    @Test
    void submit_changedRevision_throwsConflict() {
        RegexDocument stored = RegexMetadata.parse(RegexMetadataTest.document("experience", Map.of()));
        stored.setPattern("kept");
        when(submissionRepository.findFirstByDeploymentAndIdempotencyKey("test-world", "key-1")).thenReturn(Optional.empty());
        when(snapshotRepository.findById("test-world")).thenReturn(Optional.empty());
        when(regexRepository.findAllByDeploymentAndNameAndVariant("test-world", "experience", "default")).thenReturn(List.of(stored));

        assertThatThrownBy(() -> regexService.submit("key-1", "0", RegexMetadataTest.document("experience", Map.of("pattern", "other"))))
                .isInstanceOf(RegexConflictException.class)
                .hasMessage("Regex revision is immutable");
        verify(regexRepository, never()).save(any());
    }

    @Test
    void submit_promotesACandidate() {
        RegexDocument stored = RegexMetadata.parse(RegexMetadataTest.document("experience", Map.of("status", "candidate")));
        when(submissionRepository.findFirstByDeploymentAndIdempotencyKey("test-world", "key-1")).thenReturn(Optional.empty());
        when(snapshotRepository.findById("test-world")).thenReturn(Optional.empty());
        when(regexRepository.findAllByDeploymentAndNameAndVariant("test-world", "experience", "default")).thenReturn(List.of(stored));
        when(regexRepository.save(any(RegexDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(snapshotRepository.save(any(RegexSnapshotDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(submissionRepository.save(any(RegexSubmissionDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RegexSubmission submission = regexService.submit("key-1", "0", RegexMetadataTest.document("experience", Map.of("status", "active")));

        assertThat(stored.getStatus()).isEqualTo("active");
        assertThat(submission.snapshotRevision()).isEqualTo(1);
    }

    @Test
    void submit_invalidMetadata_doesNotTouchTheDatabase() {
        Map<String, Object> body = RegexMetadataTest.document("experience", Map.of("schemaVersion", 2));

        assertThatThrownBy(() -> regexService.submit("key-1", "0", body)).isInstanceOf(InvalidRegexException.class);
        verifyNoInteractions(regexRepository, snapshotRepository, submissionRepository);
    }

    @Test
    void submit_databaseFailure_throwsPersistence() {
        when(submissionRepository.findFirstByDeploymentAndIdempotencyKey("test-world", "key-1")).thenThrow(new DataAccessResourceFailureException("db down"));

        assertThatThrownBy(() -> regexService.submit("key-1", "0", RegexMetadataTest.document("experience", Map.of())))
                .isInstanceOf(RegexPersistenceException.class)
                .hasMessage("Failed to save regex");
    }

    private static RegexSnapshotDocument snapshot(long revision) {
        RegexSnapshotDocument snapshot = new RegexSnapshotDocument();
        snapshot.setDeployment("test-world");
        snapshot.setRevision(revision);
        return snapshot;
    }

    private static RegexDocument stored(String name, String variant, int revision) {
        RegexDocument document = new RegexDocument();
        document.setSchemaVersion(1);
        document.setContractVersion(1);
        document.setName(name);
        document.setVariant(variant);
        document.setRevision(revision);
        document.setStatus("active");
        return document;
    }
}
