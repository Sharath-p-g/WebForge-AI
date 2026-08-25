package com.webforge.dto;

import java.time.Instant;

public record WebsiteBlueprintResponse(
        Long id,
        Long projectId,
        String designSystem,
        String siteArchitecture,
        String pageStructure,
        String components,
        String responsiveStrategy,
        String functionalRequirements,
        String contentStrategy,
        String blueprintSummary,
        Instant createdAt,
        Instant updatedAt
) {
}