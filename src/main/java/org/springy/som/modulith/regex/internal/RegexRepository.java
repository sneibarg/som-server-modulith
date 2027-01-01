package org.springy.som.modulith.regex.internal;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface RegexRepository extends MongoRepository<RegexDocument, String> {
    List<RegexDocument> findAllByDeploymentAndStatus(String deployment, String status);

    List<RegexDocument> findAllByDeploymentAndNameAndVariant(String deployment, String name, String variant);
}
