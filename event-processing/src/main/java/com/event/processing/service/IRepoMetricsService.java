package com.event.processing.service;

import com.event.processing.common.dto.GitHubPullRequestEvent;

public interface IRepoMetricsService {

    void captureGitHubPullRequestEvent(GitHubPullRequestEvent gitHubPullRequestEvent);
}
