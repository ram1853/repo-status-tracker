package com.event.processing.service.impl;

import com.event.processing.common.dto.GitHubPullRequestEvent;
import com.event.processing.common.dto.GitHubWorkflowRunEvent;
import com.event.processing.service.IDeploymentEventsService;
import com.event.processing.service.IGitHubEventService;
import com.event.processing.common.dto.PullRequestProcessingResult;
import com.event.processing.service.IPullRequestDetailsService;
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

@Service
@Slf4j
public class GitHubEventServiceImpl implements IGitHubEventService {

    private final IPullRequestDetailsService pullRequestDetailsService;
    private final IRepoMetricsService repoMetricsService;
    private final IDeploymentEventsService deploymentEventsService;
    private final RestClient restClient;

    @Value("${REPO_REGISTRATION_API_URL}")
    private String registrationApiUrl;

    @Autowired
    public GitHubEventServiceImpl(IPullRequestDetailsService pullRequestDetailsService,
                                  IRepoMetricsService repoMetricsService,
                                  IDeploymentEventsService deploymentEventsService,
                                  RestClient restClient) {
        this.pullRequestDetailsService = pullRequestDetailsService;
        this.repoMetricsService = repoMetricsService;
        this.deploymentEventsService = deploymentEventsService;
        this.restClient = restClient;
    }

    @Override
    @Transactional
    public void captureGitHubPullRequestEvent(GitHubPullRequestEvent event) {
        log.info("captureGitHubPullRequestEvent, event: {}", event);

        if (isInEligibleEvent(event.pullRequest().base().ref(), event.repository().name())) return;

        PullRequestProcessingResult result = pullRequestDetailsService.saveAndReturnResult(event);

        // null means the PR was skipped (created before registration) — do not update metrics
        if (result != null) {
            repoMetricsService.updatePullRequestMetrics(event, result);
        }
    }

    @Override
    @Transactional
    public void captureGitHubDeploymentStatus(GitHubWorkflowRunEvent event) {
        log.info("captureGitHubDeploymentStatus, event: {}", event);
        GitHubWorkflowRunEvent.WorkflowRun workflowRun = event.workflowRun();
        GitHubWorkflowRunEvent.Repository repository = event.repository();

        if (isInEligibleEvent(workflowRun.headBranch(), repository.name())) return;

        repoMetricsService.updateDeploymentMetrics(event);
        deploymentEventsService.saveDeploymentEvent(event);
    }

    private boolean isInEligibleEvent(String baseBranch, String repoName) {
        if (!"main".equals(baseBranch)) {
            log.info("Base branch is not main, skipping");
            return true;
        }

        if (!isRepoRegistered(repoName)) {
            log.warn("Repo {} is not registered for monitoring, skipping", repoName);
            return true;
        }
        return false;
    }

    private boolean isRepoRegistered(String repo) {
        URI uri = UriComponentsBuilder
                .fromUriString(registrationApiUrl)
                .pathSegment("api", "v1", "registration", repo)
                .build()
                .toUri();

        ResponseEntity<Void> response = restClient.get().uri(uri)
                .exchange((request, resp) -> ResponseEntity.status(resp.getStatusCode()).build());

        return response.getStatusCode().value() != HttpStatus.NOT_FOUND.value();
    }
}
