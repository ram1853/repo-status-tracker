package com.event.processing.service;

import com.event.processing.common.dto.GitHubWorkflowRunEvent;

public interface IDeploymentEventsService {

    void saveDeploymentEvent(GitHubWorkflowRunEvent event);
}
