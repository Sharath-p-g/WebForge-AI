package com.webforge.dto;

import java.time.Instant;

public record WebsiteSpecificationResponse(
        Long id,
        Long projectId,
        String siteConfig,
        String pages,
        String components,
        String routes,
        String content,
        String interactions,
        String styling,
        String specificationSummary,
        Instant createdAt,
        Instant updatedAt
) {
}