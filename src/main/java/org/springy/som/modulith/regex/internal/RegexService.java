package org.springy.som.modulith.regex.internal;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springy.som.modulith.regex.api.RegexApi;
import org.springy.som.modulith.regex.api.RegexSnapshot;
import org.springy.som.modulith.regex.api.RegexSubmission;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class RegexService implements RegexApi {
    private final RegexRepository regexRepository;
    private final RegexSnapshotRepository snapshotRepository;
    private final RegexSubmissionRepository submissionRepository;
    private final ObjectMapper json = new ObjectMapper().configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);

    public RegexService(RegexRepository regexRepository, RegexSnapshotRepository snapshotRepository, RegexSubmissionRepository submissionRepository) {
        this.regexRepository = regexRepository;
        this.snapshotRepository = snapshotRepository;
        this.submissionRepository = submissionRepository;
    }

    @Override
    public RegexSnapshot load(String deployment) {
        String key = requiredDeployment(deployment);
        try {
            long revision = snapshotRepository.findById(key).map(RegexSnapshotDocument::getRevision).orElse(0L);
            List<RegexDocument> documents = new ArrayList<>();
            for (RegexDocument document : present(regexRepository.findAllByDeploymentAndStatus(key, "active"))) {
                if (document.getSchemaVersion() == ExtractionCatalog.SCHEMA_VERSION && document.getContractVersion() == ExtractionCatalog.CONTRACT_VERSION) {
                    documents.add(document);
                }
            }
            documents.sort(Comparator.comparing(RegexDocument::getName).thenComparing(RegexDocument::getVariant).thenComparingInt(RegexDocument::getRevision));
            return new RegexSnapshot(key, ExtractionCatalog.SCHEMA_VERSION, ExtractionCatalog.CONTRACT_VERSION, revision, documents);
        } catch (DataAccessException ex) {
            log.warn("DB failure loading regex deployment={}", key, ex);
            throw new RegexPersistenceException("Failed to load regex");
        }
    }

    @Override
    @Transactional
    public RegexSubmission submit(String idempotencyKey, String expectedRevision, Map<String, Object> body) {
        Map<String, Object> document = body == null ? new LinkedHashMap<>() : new LinkedHashMap<>(body);
        document.remove("_id");
        RegexDocument incoming = RegexMetadata.parse(document);
        String key = requiredKey(idempotencyKey);
        long expected = snapshotRevision(expectedRevision);
        String deployment = incoming.getDeployment();
        // A retry of the same key returns the recorded result before If-Match is checked again.
        try {
            String hash = requestHash(expected, document);
            RegexSubmissionDocument existing = submissionRepository.findFirstByDeploymentAndIdempotencyKey(deployment, key).orElse(null);
            if (existing != null) {
                if (!hash.equals(existing.getRequestHash())) {
                    throw new RegexConflictException("Idempotency key was already used");
                }
                return new RegexSubmission(existing.getSnapshotRevision(), json.readValue(existing.getOutcomeJson(), RegexDocument.class));
            }
            RegexSnapshotDocument snapshot = snapshotRepository.findById(deployment).orElseGet(() -> newSnapshot(deployment));
            if (snapshot.getRevision() != expected) {
                throw new RegexConflictException("snapshot revision does not match");
            }
            boolean changed = false;
            List<RegexDocument> revisions = present(regexRepository.findAllByDeploymentAndNameAndVariant(deployment, incoming.getName(), incoming.getVariant()));
            RegexDocument same = null;
            List<RegexDocument> others = new ArrayList<>();
            for (RegexDocument revision : revisions) {
                if (revision.getRevision() == incoming.getRevision()) {
                    same = revision;
                } else {
                    others.add(revision);
                }
            }
            RegexDocument outcome;
            if (same == null) {
                if ("active".equals(incoming.getStatus())) {
                    retireActive(others);
                    changed = true;
                }
                outcome = regexRepository.save(incoming);
            } else if (!sameFacts(same, incoming)) {
                throw new RegexConflictException("Regex revision is immutable");
            } else if (!same.getStatus().equals(incoming.getStatus())) {
                if (!canChange(same.getStatus(), incoming.getStatus())) {
                    throw new RegexConflictException("Regex status cannot change from " + same.getStatus() + " to " + incoming.getStatus());
                }
                boolean wasActive = "active".equals(same.getStatus());
                same.setStatus(incoming.getStatus());
                outcome = regexRepository.save(same);
                if ("active".equals(incoming.getStatus())) {
                    retireActive(others);
                    changed = true;
                } else if (wasActive) {
                    changed = true;
                }
            } else {
                if ("active".equals(incoming.getStatus()) && retireActive(others)) {
                    changed = true;
                }
                outcome = same;
            }
            if (changed) {
                snapshot.setRevision(snapshot.getRevision() + 1);
                snapshotRepository.save(snapshot);
            }
            String outcomeJson = json.writeValueAsString(outcome);
            RegexSubmissionDocument submission = new RegexSubmissionDocument();
            submission.setDeployment(deployment);
            submission.setIdempotencyKey(key);
            submission.setRequestHash(hash);
            submission.setSnapshotRevision(snapshot.getRevision());
            submission.setOutcomeJson(outcomeJson);
            submissionRepository.save(submission);
            return new RegexSubmission(snapshot.getRevision(), json.readValue(outcomeJson, RegexDocument.class));
        } catch (DataAccessException ex) {
            log.warn("DB failure saving regex deployment={} name={}", deployment, incoming.getName(), ex);
            throw new RegexPersistenceException("Failed to save regex");
        } catch (JsonProcessingException ex) {
            log.warn("Stored regex submission could not be read deployment={}", deployment, ex);
            throw new RegexPersistenceException("Failed to load regex");
        }
    }

    private boolean retireActive(List<RegexDocument> others) {
        boolean retired = false;
        for (RegexDocument other : others) {
            if ("active".equals(other.getStatus())) {
                other.setStatus("retired");
                regexRepository.save(other);
                retired = true;
            }
        }
        return retired;
    }

    private static boolean canChange(String from, String to) {
        if ("candidate".equals(from)) {
            return "active".equals(to) || "rejected".equals(to) || "retired".equals(to);
        }
        return "active".equals(from) && "retired".equals(to);
    }

    private static boolean sameFacts(RegexDocument left, RegexDocument right) {
        return left.getSchemaVersion() == right.getSchemaVersion()
                && left.getContractVersion() == right.getContractVersion()
                && left.getName().equals(right.getName())
                && left.getCategory().equals(right.getCategory())
                && left.getVariant().equals(right.getVariant())
                && left.getRevision() == right.getRevision()
                && left.getDeployment().equals(right.getDeployment())
                && left.getPattern().equals(right.getPattern())
                && left.getFlags().equals(right.getFlags())
                && left.getMethod().equals(right.getMethod())
                && left.getInputScope().equals(right.getInputScope())
                && left.getNormalization().equals(right.getNormalization())
                && left.getContexts().equals(right.getContexts())
                && left.getCaptureContract().equals(right.getCaptureContract())
                && left.getExamples().equals(right.getExamples())
                && left.getCounterexamples().equals(right.getCounterexamples())
                && left.getProvenance().equals(right.getProvenance());
    }

    private static RegexSnapshotDocument newSnapshot(String deployment) {
        RegexSnapshotDocument snapshot = new RegexSnapshotDocument();
        snapshot.setDeployment(deployment);
        snapshot.setRevision(0);
        return snapshot;
    }

    private String requestHash(long expectedRevision, Map<String, Object> body) throws JsonProcessingException {
        Map<String, Object> signed = new LinkedHashMap<>();
        signed.put("body", body);
        signed.put("expectedRevision", expectedRevision);
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(json.writeValueAsBytes(signed));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is required", ex);
        }
    }

    private static String requiredDeployment(String deployment) {
        if (deployment == null || deployment.strip().isEmpty()) {
            throw new InvalidRegexException("Regex deployment must be nonblank text");
        }
        return deployment;
    }

    private static String requiredKey(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.strip().isEmpty()) {
            throw new InvalidRegexException("Idempotency-Key must be nonblank text");
        }
        return idempotencyKey.strip();
    }

    private static long snapshotRevision(String header) {
        if (header == null) {
            throw new InvalidRegexException("If-Match must be the snapshot revision");
        }
        String token = header.strip();
        if (token.length() >= 2 && token.charAt(0) == '"' && token.charAt(token.length() - 1) == '"') {
            token = token.substring(1, token.length() - 1).strip();
        }
        if (token.isEmpty() || !token.chars().allMatch(Character::isDigit)) {
            throw new InvalidRegexException("If-Match must be the snapshot revision");
        }
        try {
            return Long.parseLong(token);
        } catch (NumberFormatException ex) {
            throw new InvalidRegexException("If-Match must be the snapshot revision");
        }
    }

    private static <T> List<T> present(List<T> values) {
        return values == null ? List.of() : values;
    }
}
