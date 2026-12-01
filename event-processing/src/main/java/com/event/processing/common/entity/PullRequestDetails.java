package com.event.processing.common.entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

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

    private String createdAt;

    private String closedAt;

    private String mergedAt;

    private Long timeToMergeSeconds;
}
