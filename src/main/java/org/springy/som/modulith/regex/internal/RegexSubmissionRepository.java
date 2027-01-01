package org.springy.som.modulith.regex.internal;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface RegexSubmissionRepository extends MongoRepository<RegexSubmissionDocument, String> {
    Optional<RegexSubmissionDocument> findFirstByDeploymentAndIdempotencyKey(String deployment, String idempotencyKey);
}
