package com.repo.registration.common.dto.response;

import java.util.List;

public record RegistrationDetailDto(String repo, String eventUrl, List<String>events, String createdAt) {
}
