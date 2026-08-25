package com.webforge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ProjectRequest(
        @NotBlank(message = "Company name is required") @Size(max = 255) String companyName,
        @Size(max = 500) String companyWebsite,
        @NotBlank(message = "Industry is required") @Size(max = 255) String industry,
        @NotBlank(message = "Location is required") @Size(max = 255) String location,
        @Size(max = 5000) String companyDescription,
        @NotBlank(message = "Website goal is required") @Size(max = 5000) String websiteGoal,
        @NotBlank(message = "Target audience is required") @Size(max = 5000) String targetAudience,
        List<@NotBlank(message = "Required pages cannot contain blank values") @Size(max = 255) String> requiredPages,
        List<@NotBlank(message = "Required features cannot contain blank values") @Size(max = 255) String> requiredFeatures,
        @Size(max = 5000) String designPreferences,
        List<@NotBlank(message = "Reference websites cannot contain blank values") @Size(max = 500) String> referenceWebsites,
        List<@NotBlank(message = "Competitor websites cannot contain blank values") @Size(max = 500) String> competitorWebsites
) {
}
