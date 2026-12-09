package com.event.processing.service;

import com.event.processing.common.dto.GitHubPullRequestEvent;
import com.event.processing.common.dto.PullRequestProcessingResult;

public interface IRepoMetricsService {

    /**
     * Updates the RepoMetrics counters for the given PR event.
     */
    void updateMetrics(GitHubPullRequestEvent event, PullRequestProcessingResult result);
}
