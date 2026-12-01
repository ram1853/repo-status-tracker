package com.repo.registration.controller;

import com.repo.registration.common.dto.request.RegistrationRequest;
import com.repo.registration.common.dto.response.RegistrationDetailDto;
import com.repo.registration.common.dto.response.RegistrationResponse;
import com.repo.registration.service.IRegistrationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("v1/registration")
@Slf4j
public class RegistrationController {

    private final IRegistrationService registrationService;

    @Autowired
    public RegistrationController(IRegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping("{repo}/create")
    public ResponseEntity<RegistrationResponse> registerWebHookForRepo(@RequestBody RegistrationRequest registrationRequest,
                                                                       @PathVariable String repo, @RequestHeader("Authorization") String token){
        log.info("registerWebHookForRepo, registrationRequest: {}, repo: {}", registrationRequest, repo);

        int statusCode = registrationService.registerWebHookForRepo(registrationRequest, repo, token);

        if(statusCode == HttpStatus.CREATED.value()) {
            if(registrationService.saveRegistrationDetail(registrationRequest, repo)){
                return ResponseEntity.ok(new RegistrationResponse("Repo successfully registered"));
            }
            return ResponseEntity.status(HttpStatus.MULTI_STATUS)
                    .body(new RegistrationResponse("Repo registered, but state is not saved - contact Admin to reconcile state"));
        }
        return ResponseEntity.status(HttpStatusCode.valueOf(statusCode))
                .body(new RegistrationResponse("Repo registration failed"));
    }

    @GetMapping("{repo}")
    public ResponseEntity<RegistrationDetailDto> getRegistrationDetail(@PathVariable String repo) {
        log.info("getRegistrationDetail, repo: {}", repo);
        RegistrationDetailDto registrationDetailDto = registrationService.getRegistrationDetail(repo);
        if(registrationDetailDto == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
        }
        return ResponseEntity.ok(registrationDetailDto);
    }
}
