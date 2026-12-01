package com.event.processing.common.entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("RepoMetrics")
@Setter
@Getter
public class RepoMetrics {

    @Id
    private String id;

    private Long totalFeaturePushes;

    private Long totalPRsToMain;

    private Long totalPRsOpen;

    private Long totalPRsClosed;

    private Long totalPRsMerged;

    private Long cumulativeMergeTimeSeconds;
}
