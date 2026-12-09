package com.event.processing.service;

import com.event.processing.common.dto.GitHubPullRequestEvent;

public interface IGitHubEventService {

    void captureGitHubPullRequestEvent(GitHubPullRequestEvent event);
}
