package com.event.processing.common.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GitHubWorkflowRunEvent(String action, @JsonProperty("workflow_run") WorkflowRun workflowRun, Repository repository) {
    public record WorkflowRun(String id, String name, @JsonProperty("created_at") String createdAt,
                              @JsonProperty("updated_at") String updatedAt,
                              @JsonProperty("head_branch") String headBranch, String conclusion) {}
    public record Repository(String name) {}
}
