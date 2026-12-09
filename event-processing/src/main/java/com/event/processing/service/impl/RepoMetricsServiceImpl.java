package com.event.processing.service.impl;

import com.event.processing.common.dto.GitHubPullRequestEvent;
import com.event.processing.common.entity.PullRequestDetails;
import com.event.processing.common.entity.RepoMetrics;
import com.event.processing.repository.PullRequestDetailsRepository;
import com.event.processing.repository.RepoMetricsRepository;
import com.event.processing.service.IRepoMetricsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
@Slf4j
public class RepoMetricsServiceImpl implements IRepoMetricsService {

    private final RepoMetricsRepository repoMetricsRepository;
    private final PullRequestDetailsRepository pullRequestDetailsRepository;
    private final RestClient restClient;

    @Value("${REPO_REGISTRATION_API_URL}")
    private String registrationApiUrl;

    @Autowired
    public RepoMetricsServiceImpl(RepoMetricsRepository repoMetricsRepository,
                                  PullRequestDetailsRepository pullRequestDetailsRepository,
                                  RestClient restClient) {
        this.repoMetricsRepository = repoMetricsRepository;
        this.pullRequestDetailsRepository = pullRequestDetailsRepository;
        this.restClient = restClient;
    }

    @Override
    @Transactional
    public void captureGitHubPullRequestEvent(GitHubPullRequestEvent event){
        var pullRequest = event.pullRequest();
        String repo = event.repository().name();

        // Only consider PRs targeting main
        if (!"main".equals(pullRequest.base().ref())) {
            log.info("Base branch is not main, skipping");
            return;
        }

        URI uri = UriComponentsBuilder
                .fromUriString(registrationApiUrl)
                .pathSegment("api", "v1", "registration", repo)
                .build()
                .toUri();

        ResponseEntity<Void> responseEntity = restClient.get().uri(uri)
                .exchange((request, response) ->
                        ResponseEntity.status(response.getStatusCode()).build());
        if(responseEntity.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
            log.warn("Repo {} is not registered for monitoring, skipping", repo);
            return;
        }

        if(savePullRequestDetails(event)) saveRepoMetricsDetails(event);
    }

    private boolean savePullRequestDetails(GitHubPullRequestEvent event) {
        try {
            log.info("savePullRequestDetails, event: {}", event);

            var pullRequest = event.pullRequest();
            String state = pullRequest.state();
            boolean merged = pullRequest.merged();

            String id = event.repository().name()+"#"+event.number();

            Optional<PullRequestDetails> pullRequestDetails =
                    pullRequestDetailsRepository.findById(id);

            if(pullRequestDetails.isEmpty()) {
                if("open".equals(state)) {
                    PullRequestDetails prd = new PullRequestDetails();
                    prd.setId(id);
                    prd.setCreatedAt(pullRequest.createdAt());
                    prd.setTitle(pullRequest.title());
                    prd.setState(state);

                    pullRequestDetailsRepository.insert(prd);
                    log.info("Created PullRequestDetails for PR: {}", id);
                }else {
                    log.warn("PRs created before repo-registration are not considered. PullRequest id: {}", id);
                    return false;
                }
            }else {
                if("open".equals(state)) {
                    //This is a PR which is re-opened from a closed state.
                    //The initial time of the PR creation is only considered, not the time of re-opening.
                    pullRequestDetailsRepository.savePullRequestReOpened(id,null,state);
                }
            }

            if ("closed".equals(state)) {
                if (merged) {
                    Instant createdAt = Instant.parse(pullRequestDetails.get().getCreatedAt());
                    Instant mergedAt = Instant.parse(pullRequest.mergedAt());
                    long timeToMergeSeconds = Duration.between(createdAt, mergedAt).getSeconds();

                    pullRequestDetailsRepository.savePullRequestMerged(id, pullRequest.mergedAt(), "merged",
                            timeToMergeSeconds);
                    log.info("merged time PR is saved");
                } else {
                    pullRequestDetailsRepository.savePullRequestClosed(id, pullRequest.closedAt(), "closed");
                    log.info("closed time PR is saved");
                }
            }
            return true;
        } catch (Exception e) {
            log.error("while saving in PullRequestDetails", e);
            throw e;
        }
    }

    private void saveRepoMetricsDetails(GitHubPullRequestEvent event) {
        try {
            log.info("saveRepoMetricsDetails, event: {}", event);

            var pullRequest = event.pullRequest();

            String id = event.repository().name();
            String state = pullRequest.state();
            boolean merged = pullRequest.merged();

            Optional<RepoMetrics> repoMetrics = repoMetricsRepository.findById(id);

            if (repoMetrics.isEmpty()) {
                RepoMetrics metrics = new RepoMetrics();
                metrics.setId(id);

                if ("open".equals(state)) {
                    metrics.setTotalPRsOpen(1L);
                } else {
                    log.warn("PRs created before Repo Registration are not considered. RepoMetrics id: {}", id);
                    return;
                }

                repoMetricsRepository.insert(metrics);
                log.info("Created RepoMetrics for repository: {}", id);
                return;
            }

            switch (state) {
                case "open" -> {
                    String prId = event.repository().name()+"#"+event.number();
                    Optional<PullRequestDetails> pullRequestDetails =
                            pullRequestDetailsRepository.findById(prId);
                    if(pullRequestDetails.isEmpty()) {
                        throw new RuntimeException("Inconsistent DB state for PR: "+ prId);
                    }
                    if("closed".equals(pullRequestDetails.get().getState())) {
                        repoMetricsRepository.updatePRsClosed(id, -1L);
                        log.info("PRsClosed decremented for {}", id);
                    }
                    repoMetricsRepository.updatePRsOpen(id, 1L);
                    log.info("PRsOpen incremented for {}", id);
                }

                case "closed" -> {
                    repoMetricsRepository.updatePRsOpen(id, -1L);

                    if (merged) {
                        repoMetricsRepository.updatePRsMerged(id, 1L);
                        log.info("PRsMerged incremented for {}", id);
                    } else {
                        repoMetricsRepository.updatePRsClosed(id, 1L);
                        log.info("PRsClosed incremented for {}", id);
                    }
                }

                default -> log.info("Ignoring PR state: {}", state);
            }

        } catch (Exception e) {
            log.error("while saving in RepoMetrics", e);
            throw e;
        }
    }
}
