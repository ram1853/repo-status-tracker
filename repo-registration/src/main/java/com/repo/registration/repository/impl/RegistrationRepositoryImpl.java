package com.repo.registration.repository.impl;

import com.repo.registration.common.constant.Constants;
import com.repo.registration.common.dto.request.RegistrationRequest;
import com.repo.registration.common.entity.RegistrationDetail;
import com.repo.registration.repository.IRegistrationRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Repository;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;

import java.net.URI;

@Repository
@Slf4j
public class RegistrationRepositoryImpl implements IRegistrationRepository {

    @Value("${github.host}")
    private String githubHost;

    @Value("${github.scheme}")
    private String githubScheme;

    @Value("${github.port}")
    private String githubPort;

    @Value("${owner}")
    private String owner;

    private final RestClient restClient;

    private final DynamoDbEnhancedClient dynamoDbEnhancedClient;

    @Autowired
    public RegistrationRepositoryImpl(RestClient restClient, DynamoDbEnhancedClient dynamoDbEnhancedClient) {
        this.restClient = restClient;
        this.dynamoDbEnhancedClient = dynamoDbEnhancedClient;
    }

    @Override
    public int registerWebHookForRepo(RegistrationRequest registrationRequest, String repo, String token) {
        log.info("registerWebHookForRepo, calling github webhook API");

        URI uri = UriComponentsBuilder.newInstance().scheme(githubScheme)
                .host(githubHost)
                .port(githubPort)
                .path("repos/")
                .path(owner)
                .path("/")
                .path(repo)
                .path("/")
                .path("hooks")
                .build().toUri();

        ResponseEntity<Void> response = restClient.post()
                .uri(uri)
                .header("Authorization", "Bearer "+token)
                .body(registrationRequest)
                .retrieve()
                .toBodilessEntity();

        log.info("registerWebHookForRepo, response {}", response.getStatusCode());
        return response.getStatusCode().value();
    }

    @Override
    public boolean saveRegistrationDetail(RegistrationDetail registrationDetail) {
        try {
            log.info("saveRegistrationDetail, saving registrationDetail to Dynamo: {}", registrationDetail);
            DynamoDbTable<RegistrationDetail> table = dynamoDbEnhancedClient
                    .table(Constants.REGISTRATION_DETAIL_TABLE, RegistrationDetail.REGISTRATION_DETAIL_TABLE_SCHEMA);
            table.putItem(registrationDetail);
            log.info("saveRegistrationDetail, Successfully saved");
            return true;
        } catch (DynamoDbException e) {
            log.error("Error saving RegistrationDetail", e);
            return false;
        }
    }

    @Override
    public RegistrationDetail getRegistrationDetail(String repo) {
        try {
            log.info("getRegistrationDetail, repo: {}", repo);
            DynamoDbTable<RegistrationDetail> table = dynamoDbEnhancedClient
                    .table(Constants.REGISTRATION_DETAIL_TABLE, RegistrationDetail.REGISTRATION_DETAIL_TABLE_SCHEMA);
            return table.getItem(Key.builder().partitionValue(repo).build());
        } catch (DynamoDbException e) {
            log.error("Error fetching RegistrationDetail", e);
            throw e;
        }
    }
}
