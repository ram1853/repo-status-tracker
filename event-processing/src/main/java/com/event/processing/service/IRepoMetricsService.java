package com.event.processing.service;

import com.event.processing.common.dto.GitHubPullRequestEvent;
import com.event.processing.common.dto.GitHubWorkflowRunEvent;
import com.event.processing.common.dto.PullRequestProcessingResult;

public interface IRepoMetricsService {

    /**
     * Updates the RepoMetrics counters for the given PR event.
     */
    void updatePullRequestMetrics(GitHubPullRequestEvent event, PullRequestProcessingResult result);

    void updateDeploymentMetrics(GitHubWorkflowRunEvent.WorkflowRun event);
}
