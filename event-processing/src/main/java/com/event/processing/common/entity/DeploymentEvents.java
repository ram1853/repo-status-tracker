package com.event.processing.common.entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("DeploymentEvents")
@Getter
@Setter
public class DeploymentEvents {

    @Id
    private String id; //repo#workflow_run_id

    private String status;

    private Instant deployedAt;

    private Long deploymentDurationSeconds;
}
