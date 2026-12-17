package com.event.processing.service.impl;

import com.event.processing.common.dto.GitHubPullRequestEvent;
import com.event.processing.common.entity.PullRequestDetails;
import com.event.processing.repository.PullRequestDetailsRepository;
import com.event.processing.service.IPullRequestDetailsService;
import com.event.processing.common.dto.PullRequestProcessingResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
@Slf4j
public class PullRequestDetailsServiceImpl implements IPullRequestDetailsService {

    private final PullRequestDetailsRepository pullRequestDetailsRepository;

    @Autowired
    public PullRequestDetailsServiceImpl(PullRequestDetailsRepository pullRequestDetailsRepository) {
        this.pullRequestDetailsRepository = pullRequestDetailsRepository;
    }

    @Override
    public PullRequestProcessingResult saveAndReturnResult(GitHubPullRequestEvent event) {
        var pullRequest = event.pullRequest();
        String id = event.repository().name() + "#" + event.number();
        String state = pullRequest.state();
        boolean merged = pullRequest.merged();

        Optional<PullRequestDetails> existing = pullRequestDetailsRepository.findById(id);

        if (existing.isEmpty()) {
            if ("open".equals(state)) {
                PullRequestDetails prd = new PullRequestDetails();
                prd.setId(id);
                prd.setCreatedAt(Instant.parse(pullRequest.createdAt()));
                prd.setTitle(pullRequest.title());
                prd.setState(state);
                prd.setUrl(pullRequest.url());
                pullRequestDetailsRepository.insert(prd);
                log.info("Created PullRequestDetails for PR: {}", id);
                return new PullRequestProcessingResult(null, null); // new PR, no previous state
            } else {
                log.warn("PR created before repo registration, skipping. PR id: {}", id);
                return null; // signal to skip metrics update entirely
            }
        }

        // Capture previous state before any update
        String previousState = existing.get().getState();
        Long timeToMergeSeconds = null;

        if ("open".equals(state)) {
            //Even when PR is re-opened, the initial PR's creation time is what GitHub sends us.
            pullRequestDetailsRepository.savePullRequestReOpened(id, null, state);
            log.info("PR reopened, PullRequestDetails updated for: {}", id);
        } else if ("closed".equals(state)) {
            if (merged) {
                Instant createdAt = existing.get().getCreatedAt();
                Instant mergedAt = Instant.parse(pullRequest.mergedAt());
                timeToMergeSeconds = Duration.between(createdAt, mergedAt).getSeconds();
                pullRequestDetailsRepository.savePullRequestMerged(id, mergedAt, "merged", timeToMergeSeconds);
                log.info("PR merged, PullRequestDetails updated for: {}", id);
            } else {
                pullRequestDetailsRepository.savePullRequestClosed(id, Instant.parse(pullRequest.closedAt()), "closed");
                log.info("PR closed, PullRequestDetails updated for: {}", id);
            }
        }

        return new PullRequestProcessingResult(previousState, timeToMergeSeconds);
    }
}
