package com.webforge.dto;

import com.webforge.model.ResearchStatus;

import java.time.Instant;

public record ResearchResponse(
        Long id,
        Long projectId,
        ResearchStatus status,
        String companyOverview,
        String productsAndServices,
        String targetMarket,
        String competitors,
        String positioning,
        String designInsights,
        String researchSummary,
        Instant createdAt,
        Instant updatedAt
) {
}