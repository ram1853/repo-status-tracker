package com.event.processing.common.entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("PullRequestDetails")
@Getter
@Setter
public class PullRequestDetails {

    @Id
    private String id; //repo#prNumber

    private String state;

    private String title;

    private String author;

    private String sourceBranch;

    private String prUrl;

    private Instant createdAt;

    private Instant closedAt;

    private Instant mergedAt;

    private Long timeToMergeSeconds;
}
