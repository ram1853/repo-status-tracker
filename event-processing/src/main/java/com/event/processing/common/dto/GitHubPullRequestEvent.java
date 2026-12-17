package com.event.processing.common.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GitHubPullRequestEvent(Long number, @JsonProperty("pull_request") PullRequest pullRequest, Repository repository) {
    public record PullRequest(String state, String title, Head head, Base base,
                              boolean merged, @JsonProperty("created_at") String createdAt,
                              @JsonProperty("closed_at") String closedAt,
                              @JsonProperty("merged_at") String mergedAt,
                              @JsonProperty("html_url") String url) {
        public record Head(String ref) {}
        public record Base(String ref) {}
    }
    public record Repository(String name) {}
}
