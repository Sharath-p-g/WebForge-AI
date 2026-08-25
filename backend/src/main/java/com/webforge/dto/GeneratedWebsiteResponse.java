package com.webforge.dto;

import com.webforge.model.GeneratedWebsiteStatus;

import java.time.Instant;

public record GeneratedWebsiteResponse(
        Long id,
        Long projectId,
        GeneratedWebsiteStatus status,
        String files,
        String packageJson,
        String generationSummary,
        String errorMessage,
        Instant createdAt,
        Instant updatedAt
) {
}
