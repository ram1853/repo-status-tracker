package com.repo.registration.service;

import com.repo.registration.common.dto.request.RegistrationRequest;
import com.repo.registration.common.dto.response.RegistrationDetailDto;

public interface IRegistrationService {

    int registerWebHookForRepo(RegistrationRequest registrationRequest, String repo,
                                String token);

    boolean saveRegistrationDetail(RegistrationRequest registrationRequest, String repo);

    RegistrationDetailDto getRegistrationDetail(String repo);
}
