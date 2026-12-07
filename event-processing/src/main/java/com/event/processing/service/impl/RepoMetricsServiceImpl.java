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
    public void captureGitHubPullRequestEvent(GitHubPullRequestEvent event) {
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

            Optional<PullRequestDetails> optionalPullRequestDetails =
                    pullRequestDetailsRepository.findById(id);

            if(optionalPullRequestDetails.isEmpty()) {
                if("open".equals(state)) {
                    PullRequestDetails pullRequestDetails = new PullRequestDetails();
                    pullRequestDetails.setId(id);
                    pullRequestDetails.setCreatedAt(pullRequest.createdAt());

                    pullRequestDetailsRepository.insert(pullRequestDetails);
                    log.info("Created PullRequestDetails for PR: {}", id);
                }else {
                    log.warn("PRs created before repo-registration are not considered");
                    return false;
                }
            }

            if ("closed".equals(state)) {
                if (merged) {
                    pullRequestDetailsRepository.savePullRequestMergedTime(id, pullRequest.mergedAt());
                    log.info("merged time PR is saved");
                } else {
                    pullRequestDetailsRepository.savePullRequestClosedTime(id, pullRequest.closedAt());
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

            Optional<RepoMetrics> optionalMetrics = repoMetricsRepository.findById(id);

            if (optionalMetrics.isEmpty()) {
                RepoMetrics metrics = new RepoMetrics();
                metrics.setId(id);

                if ("opened".equals(state)) {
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
                case "opened" -> {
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
