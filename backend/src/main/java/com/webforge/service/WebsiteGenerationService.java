package com.webforge.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.webforge.ai.GeminiService;
import com.webforge.dto.WebsiteSpecificationResponse;
import com.webforge.model.Project;
import com.webforge.model.Research;
import com.webforge.model.WebsiteBlueprint;
import com.webforge.model.WebsiteSpecification;
import com.webforge.repository.ProjectRepository;
import com.webforge.repository.ResearchRepository;
import com.webforge.repository.WebsiteBlueprintRepository;
import com.webforge.repository.WebsiteSpecificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WebsiteGenerationService {

    private final ProjectRepository projectRepository;
    private final ResearchRepository researchRepository;
    private final WebsiteBlueprintRepository blueprintRepository;
    private final WebsiteSpecificationRepository specificationRepository;
    private final GeminiService geminiService;
    private final ObjectMapper objectMapper;

    public WebsiteGenerationService(
            ProjectRepository projectRepository,
            ResearchRepository researchRepository,
            WebsiteBlueprintRepository blueprintRepository,
            WebsiteSpecificationRepository specificationRepository,
            GeminiService geminiService,
            ObjectMapper objectMapper
    ) {
        this.projectRepository = projectRepository;
        this.researchRepository = researchRepository;
        this.blueprintRepository = blueprintRepository;
        this.specificationRepository = specificationRepository;
        this.geminiService = geminiService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public WebsiteSpecificationResponse generateWebsiteSpecification(
            Long projectId
    ) {

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() ->
                        new ProjectNotFoundException(projectId));

        Research research = researchRepository
                .findByProjectId(projectId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "AI research must be completed before website generation."
                        )
                );

        if (research.getStatus()
                != com.webforge.model.ResearchStatus.COMPLETED) {

            throw new IllegalStateException(
                    "AI research is not completed for project "
                            + projectId
            );
        }

        WebsiteBlueprint blueprint = blueprintRepository
                .findByProjectId(projectId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Website blueprint must be generated before website generation."
                        )
                );

        WebsiteSpecification specification =
                specificationRepository
                        .findByProjectId(projectId)
                        .orElseGet(WebsiteSpecification::new);

        specification.setProject(project);

        try {

            String prompt = buildWebsiteSpecificationPrompt(
                    project,
                    research,
                    blueprint
            );

            String aiResponse =
                    geminiService.generate(prompt);

            saveSpecificationResult(
                    specification,
                    aiResponse
            );

            WebsiteSpecification saved =
                    specificationRepository.save(
                            specification
                    );

            return toResponse(
                    saved,
                    projectId
            );

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Website specification generation failed: "
                            + exception.getMessage(),
                    exception
            );
        }
    }

    @Transactional(readOnly = true)
    public WebsiteSpecificationResponse getWebsiteSpecification(
            Long projectId
    ) {

        WebsiteSpecification specification =
                specificationRepository
                        .findByProjectId(projectId)
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Website specification has not been generated for project "
                                                + projectId
                                )
                        );

        return toResponse(
                specification,
                projectId
        );
    }

    private String buildWebsiteSpecificationPrompt(
            Project project,
            Research research,
            WebsiteBlueprint blueprint
    ) {

        return """
                You are the Website Generation Planner for WebForge AI.

                Your task is to convert a client's project requirements,
                completed AI research, and website blueprint into a
                detailed implementation-ready website specification.

                IMPORTANT:

                - This is a planning stage.
                - Do NOT generate React code.
                - Do NOT generate HTML.
                - Do NOT generate CSS.
                - Do NOT generate JavaScript code.
                - Do NOT claim that you browsed or verified websites.
                - Do not copy another company's proprietary website.
                - Create an original implementation plan.
                - The result must be practical for a React frontend.
                - The result must be detailed enough for a later
                  code-generation AI to implement.
                - Return ONLY valid JSON.
                - Do not use Markdown.
                - Do not wrap the response in ```json or ```.

                REQUIRED JSON STRUCTURE:

                {
                  "siteConfig": {
                    "siteName": "",
                    "description": "",
                    "theme": "",
                    "primaryNavigation": [],
                    "defaultRoute": ""
                  },

                  "pages": [
                    {
                      "name": "",
                      "route": "",
                      "purpose": "",
                      "sections": [
                        {
                          "name": "",
                          "layout": "",
                          "content": "",
                          "components": [],
                          "primaryAction": ""
                        }
                      ]
                    }
                  ],

                  "components": [
                    {
                      "name": "",
                      "type": "",
                      "purpose": "",
                      "props": [],
                      "states": [],
                      "responsiveBehavior": ""
                    }
                  ],

                  "routes": [
                    {
                      "path": "",
                      "page": "",
                      "navigationLabel": ""
                    }
                  ],

                  "content": {
                    "headings": [],
                    "callsToAction": [],
                    "trustMessages": [],
                    "emptyStates": [],
                    "errorMessages": ""
                  },

                  "interactions": [
                    {
                      "name": "",
                      "trigger": "",
                      "behavior": "",
                      "result": ""
                    }
                  ],

                  "styling": {
                    "colors": [],
                    "typography": [],
                    "spacing": "",
                    "cards": "",
                    "buttons": "",
                    "forms": "",
                    "responsiveRules": ""
                  },

                  "specificationSummary": ""
                }

                ==============================
                CLIENT PROJECT
                ==============================

                Company:
                %s

                Website:
                %s

                Industry:
                %s

                Location:
                %s

                Company description:
                %s

                Website goal:
                %s

                Target audience:
                %s

                Required pages:
                %s

                Required features:
                %s

                Design preferences:
                %s

                Reference websites:
                %s

                Competitor websites:
                %s


                ==============================
                COMPLETED RESEARCH
                ==============================

                Company overview:
                %s

                Products and services:
                %s

                Target market:
                %s

                Competitors:
                %s

                Positioning:
                %s

                Design insights:
                %s

                Research summary:
                %s


                ==============================
                WEBSITE BLUEPRINT
                ==============================

                Design system:
                %s

                Site architecture:
                %s

                Page structure:
                %s

                Reusable components:
                %s

                Responsive strategy:
                %s

                Functional requirements:
                %s

                Content strategy:
                %s

                Blueprint summary:
                %s


                ==============================
                IMPLEMENTATION REQUIREMENTS
                ==============================

                The final specification should:

                1. Define every page and route.

                2. Define the purpose of every page section.

                3. Define reusable UI components.

                4. Define important component states.

                5. Define user interactions.

                6. Define navigation behavior.

                7. Define responsive behavior.

                8. Define content structure.

                9. Define visual styling rules.

                10. Define the minimum functionality required
                    for a convincing working prototype.

                The website must feel like a real production-quality
                website rather than a collection of unrelated mockup pages.

                For features that require external services such as
                payments, medical verification, real-time inventory,
                authentication or live databases, describe the required
                interface and prototype behavior without pretending
                those external services already exist.

                Generate the specification now.
                """.formatted(
                safe(project.getCompanyName()),
                safe(project.getCompanyWebsite()),
                safe(project.getIndustry()),
                safe(project.getLocation()),
                safe(project.getCompanyDescription()),
                safe(project.getWebsiteGoal()),
                safe(project.getTargetAudience()),
                project.getRequiredPages(),
                project.getRequiredFeatures(),
                safe(project.getDesignPreferences()),
                project.getReferenceWebsites(),
                project.getCompetitorWebsites(),

                safe(research.getCompanyOverview()),
                safe(research.getProductsAndServices()),
                safe(research.getTargetMarket()),
                safe(research.getCompetitors()),
                safe(research.getPositioning()),
                safe(research.getDesignInsights()),
                safe(research.getResearchSummary()),

                safe(blueprint.getDesignSystem()),
                safe(blueprint.getSiteArchitecture()),
                safe(blueprint.getPageStructure()),
                safe(blueprint.getComponents()),
                safe(blueprint.getResponsiveStrategy()),
                safe(blueprint.getFunctionalRequirements()),
                safe(blueprint.getContentStrategy()),
                safe(blueprint.getBlueprintSummary())
        );
    }

    private void saveSpecificationResult(
            WebsiteSpecification specification,
            String aiResponse
    ) throws Exception {

        String cleanResponse =
                cleanJsonResponse(aiResponse);

        JsonNode json =
                objectMapper.readTree(cleanResponse);

        if (!json.isObject()) {
            throw new IllegalStateException(
                    "Gemini returned an invalid website specification."
            );
        }

        specification.setSiteConfig(
                getJsonText(
                        json,
                        "siteConfig"
                )
        );

        specification.setPages(
                getJsonText(
                        json,
                        "pages"
                )
        );

        specification.setComponents(
                getJsonText(
                        json,
                        "components"
                )
        );

        specification.setRoutes(
                getJsonText(
                        json,
                        "routes"
                )
        );

        specification.setContent(
                getJsonText(
                        json,
                        "content"
                )
        );

        specification.setInteractions(
                getJsonText(
                        json,
                        "interactions"
                )
        );

        specification.setStyling(
                getJsonText(
                        json,
                        "styling"
                )
        );

        specification.setSpecificationSummary(
                getJsonText(
                        json,
                        "specificationSummary"
                )
        );
    }

    private WebsiteSpecificationResponse toResponse(
            WebsiteSpecification specification,
            Long projectId
    ) {

        return new WebsiteSpecificationResponse(
                specification.getId(),
                projectId,
                specification.getSiteConfig(),
                specification.getPages(),
                specification.getComponents(),
                specification.getRoutes(),
                specification.getContent(),
                specification.getInteractions(),
                specification.getStyling(),
                specification.getSpecificationSummary(),
                specification.getCreatedAt(),
                specification.getUpdatedAt()
        );
    }

    private String getJsonText(
            JsonNode json,
            String field
    ) {

        JsonNode value = json.get(field);

        if (value == null || value.isNull()) {
            return "";
        }

        return value.toString();
    }

    private String cleanJsonResponse(
            String response
    ) {

        if (response == null || response.isBlank()) {
            throw new IllegalStateException(
                    "Gemini returned an empty website specification."
            );
        }

        String cleaned = response.trim();

        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7);
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3);
        }

        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(
                    0,
                    cleaned.length() - 3
            );
        }

        return cleaned.trim();
    }

    private String safe(String value) {

        return value == null || value.isBlank()
                ? "Not provided"
                : value;
    }
}