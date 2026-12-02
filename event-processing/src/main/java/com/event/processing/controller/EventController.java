package com.event.processing.controller;

import com.event.processing.common.dto.GitHubPullRequestEvent;
import com.event.processing.service.IRepoMetricsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.ObjectMapper;

/*
    GraalVM needs hints for java's Record - giving it in the annotation way below.
    For 3rd party classes, annotations are not possible - so in that case use reflect-config.json way.
 */
@RegisterReflectionForBinding({
        GitHubPullRequestEvent.class,
        GitHubPullRequestEvent.PullRequest.class,
        GitHubPullRequestEvent.PullRequest.Base.class,
        GitHubPullRequestEvent.PullRequest.Head.class,
        GitHubPullRequestEvent.Repository.class
})
@RestController
@RequestMapping("v1/event")
@Slf4j
public class EventController {

    private final IRepoMetricsService repoMetricsService;
    private final ObjectMapper objectMapper;

    @Autowired
    public EventController(IRepoMetricsService repoMetricsService, ObjectMapper objectMapper) {
        this.repoMetricsService = repoMetricsService;
        this.objectMapper = objectMapper;
    }

    @PostMapping("process")
    public void repoEvent(@RequestBody Object object, @RequestHeader("X-GitHub-Event") String githubEvent){
        log.info("repoEvent, object: {}, githubEvent: {}", object, githubEvent);
        switch (githubEvent) {
            case "pull_request" -> {
                 GitHubPullRequestEvent gitHubPullRequestEvent = objectMapper.convertValue(object, GitHubPullRequestEvent.class);
                 repoMetricsService.captureGitHubPullRequestEvent(gitHubPullRequestEvent);
            }
        }
    }
}
