package com.event.processing.repository;

import com.event.processing.common.entity.DeploymentEvents;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface DeploymentEventsRepository extends MongoRepository<DeploymentEvents, String> {
}
