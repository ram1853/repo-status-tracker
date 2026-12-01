package com.event.processing.repository;

import com.event.processing.common.entity.PullRequestDetails;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.Update;

public interface PullRequestDetailsRepository extends MongoRepository<PullRequestDetails, String> {

    @Query("{ '_id': ?0 }")
    @Update("{'$set': {'closedAt': ?1 }}")
    void savePullRequestClosedTime(String id, String closedAt);

    @Query("{ '_id': ?0 }")
    @Update("{'$set': {'mergedAt': ?1 }}")
    void savePullRequestMergedTime(String id, String mergedAt);
}
