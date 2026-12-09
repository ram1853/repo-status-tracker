package com.event.processing.repository;

import com.event.processing.common.entity.RepoMetrics;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.Update;

public interface RepoMetricsRepository extends MongoRepository<RepoMetrics, String> {

    @Query("{ '_id' : ?0 }")
    @Update("{'$inc' : { 'totalPRsOpen': ?1 } }")
    void updatePRsOpen(String id, Long count);

    @Query("{ '_id' : ?0 }")
    @Update("{'$inc' : { 'totalPRsMerged': ?1, 'cumulativeMergeTimeSeconds': ?2 } }")
    void updatePRsMerged(String id, Long count, Long cumulativeMergeTimeSeconds);

    @Query("{ '_id' : ?0 }")
    @Update("{'$inc' : { 'totalPRsClosed': ?1 } }")
    void updatePRsClosed(String id, Long count);
}
