package com.event.processing.service;

import com.event.processing.common.dto.GitHubPullRequestEvent;
import com.event.processing.common.dto.PullRequestProcessingResult;

public interface IPullRequestDetailsService {

    /**
     * Persists or updates the PullRequestDetails document for the given event.
     * Returns a PullRequestProcessingResult containing:
     *   - previousState: the state of the PR before this event ("open", "closed", "merged"),
     *     or null if this is a new PR being tracked for the first time.
     * Returns null when the event is skipped entirely (e.g. PR created before repo registration).
     */
    PullRequestProcessingResult saveAndReturnResult(GitHubPullRequestEvent event);
}
