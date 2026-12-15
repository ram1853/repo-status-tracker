package com.event.processing.repository;

import com.event.processing.common.entity.PullRequestDetails;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.Update;

import java.time.Instant;

public interface PullRequestDetailsRepository extends MongoRepository<PullRequestDetails, String> {

    @Query("{ '_id': ?0 }")
    @Update("{'$set': {'closedAt': ?1, 'state': ?2 }}")
    void savePullRequestReOpened(String id, Instant closedAt, String state);

    @Query("{ '_id': ?0 }")
    @Update("{'$set': {'closedAt': ?1, 'state': ?2 }}")
    void savePullRequestClosed(String id, Instant closedAt, String state);

    @Query("{ '_id': ?0 }")
    @Update("{'$set': {'mergedAt': ?1, 'state': ?2, 'timeToMergeSeconds': ?3 }}")
    void savePullRequestMerged(String id, Instant mergedAt, String state, Long timeToMergeSeconds);
}
