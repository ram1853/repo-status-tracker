package com.event.processing.service.impl;

import com.event.processing.common.dto.GitHubWorkflowRunEvent;
import com.event.processing.common.entity.DeploymentEvents;
import com.event.processing.repository.DeploymentEventsRepository;
import com.event.processing.service.IDeploymentEventsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
@Slf4j
public class DeploymentEventsServiceImpl implements IDeploymentEventsService {

    private final DeploymentEventsRepository deploymentEventsRepository;

    @Autowired
    public DeploymentEventsServiceImpl(DeploymentEventsRepository deploymentEventsRepository) {
        this.deploymentEventsRepository = deploymentEventsRepository;
    }


    @Override
    public void saveDeploymentEvent(GitHubWorkflowRunEvent event) {
        GitHubWorkflowRunEvent.WorkflowRun workflowRun = event.workflowRun();
        String id = event.repository().name() + "#" + workflowRun.id();
        Optional<DeploymentEvents> existingDeployment = deploymentEventsRepository.findById(id);

        if(existingDeployment.isEmpty()) {
            Instant createdAt = Instant.parse(workflowRun.createdAt());
            Instant updatedAt = Instant.parse(workflowRun.updatedAt());
            DeploymentEvents deploymentEvents = new DeploymentEvents();
            deploymentEvents.setId(id);
            deploymentEvents.setStatus(workflowRun.conclusion());
            deploymentEvents.setDeployedAt(updatedAt);
            deploymentEvents.setDeploymentDurationSeconds(Duration.between(createdAt, updatedAt).getSeconds());
            deploymentEventsRepository.save(deploymentEvents);
        }else {
            log.error("Same deploymentID received. Re-running a job is not considered");
        }
    }
}
