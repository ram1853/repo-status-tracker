package com.event.processing.service.impl;

import com.event.processing.common.dto.GitHubPullRequestEvent;
import com.event.processing.common.entity.RepoMetrics;
import com.event.processing.repository.RepoMetricsRepository;
import com.event.processing.service.IRepoMetricsService;
import com.event.processing.common.dto.PullRequestProcessingResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@Slf4j
public class RepoMetricsServiceImpl implements IRepoMetricsService {

    private final RepoMetricsRepository repoMetricsRepository;

    @Autowired
    public RepoMetricsServiceImpl(RepoMetricsRepository repoMetricsRepository) {
        this.repoMetricsRepository = repoMetricsRepository;
    }

    @Override
    public void updateMetrics(GitHubPullRequestEvent event, PullRequestProcessingResult result) {
        String repoId = event.repository().name();
        String state = event.pullRequest().state();
        boolean merged = event.pullRequest().merged();

        Optional<RepoMetrics> existing = repoMetricsRepository.findById(repoId);

        if (existing.isEmpty()) {
            if (!"open".equals(state)) {
                log.warn("PR created before repo registration, skipping RepoMetrics update for: {}", repoId);
                return;
            }
            RepoMetrics metrics = new RepoMetrics();
            metrics.setId(repoId);
            metrics.setTotalPRsOpen(1L);
            repoMetricsRepository.insert(metrics);
            log.info("Created RepoMetrics for: {}", repoId);
            return;
        }

        switch (state) {
            case "open" -> {
                if ("closed".equals(result.previousState())) {
                    repoMetricsRepository.updatePRsClosed(repoId, -1L);
                    log.info("PRsClosed decremented for {}", repoId);
                }
                repoMetricsRepository.updatePRsOpen(repoId, 1L);
                log.info("PRsOpen incremented for {}", repoId);
            }

            case "closed" -> {
                repoMetricsRepository.updatePRsOpen(repoId, -1L);
                log.info("PRsOpen decremented for {}", repoId);

                if (merged) {
                    repoMetricsRepository.updatePRsMerged(repoId, 1L, result.timeToMergeSeconds());
                    log.info("PRsMerged incremented for {}", repoId);
                } else {
                    repoMetricsRepository.updatePRsClosed(repoId, 1L);
                    log.info("PRsClosed incremented for {}", repoId);
                }
            }

            default -> log.info("Ignoring PR state: {}", state);
        }
    }
}
