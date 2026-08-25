package com.webforge.dto;

import com.webforge.model.ProjectStatus;

import java.time.Instant;
import java.util.List;

public record ProjectResponse(
        Long id,
        String companyName,
        String companyWebsite,
        String industry,
        String location,
        String companyDescription,
        String websiteGoal,
        String targetAudience,
        List<String> requiredPages,
        List<String> requiredFeatures,
        String designPreferences,
        List<String> referenceWebsites,
        List<String> competitorWebsites,
        ProjectStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
