package com.event.processing.common.dto;

public record PullRequestProcessingResult(String previousState, Long timeToMergeSeconds) {}
