package com.event.processing.service;

import com.event.processing.common.dto.GitHubPullRequestEvent;
import com.event.processing.common.dto.GitHubWorkflowRunEvent;

public interface IGitHubEventService {

    void captureGitHubPullRequestEvent(GitHubPullRequestEvent event);

    void captureGitHubDeploymentStatus(GitHubWorkflowRunEvent.WorkflowRun event);
}
