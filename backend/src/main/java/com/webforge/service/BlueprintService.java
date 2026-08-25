package com.webforge.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.webforge.ai.GeminiService;
import com.webforge.dto.WebsiteBlueprintResponse;
import com.webforge.model.Project;
import com.webforge.model.Research;
import com.webforge.model.WebsiteBlueprint;
import com.webforge.repository.ProjectRepository;
import com.webforge.repository.ResearchRepository;
import com.webforge.repository.WebsiteBlueprintRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BlueprintService {

    private final ProjectRepository projectRepository;
    private final ResearchRepository researchRepository;
    private final WebsiteBlueprintRepository blueprintRepository;
    private final GeminiService geminiService;
    private final ObjectMapper objectMapper;

    public BlueprintService(
            ProjectRepository projectRepository,
            ResearchRepository researchRepository,
            WebsiteBlueprintRepository blueprintRepository,
            GeminiService geminiService,
            ObjectMapper objectMapper
    ) {
        this.projectRepository = projectRepository;
        this.researchRepository = researchRepository;
        this.blueprintRepository = blueprintRepository;
        this.geminiService = geminiService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public WebsiteBlueprintResponse generateBlueprint(Long projectId) {

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() ->
                        new ProjectNotFoundException(projectId));

        Research research = researchRepository
                .findByProjectId(projectId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "AI research must be completed before generating the website blueprint."
                        )
                );

        if (research.getStatus() != com.webforge.model.ResearchStatus.COMPLETED) {
            throw new IllegalStateException(
                    "AI research is not completed for project " + projectId
            );
        }

        WebsiteBlueprint blueprint = blueprintRepository
                .findByProjectId(projectId)
                .orElseGet(WebsiteBlueprint::new);

        blueprint.setProject(project);

        try {
            String prompt = buildBlueprintPrompt(project, research);

            String aiResponse = geminiService.generate(prompt);

            saveBlueprintResult(blueprint, aiResponse);

            WebsiteBlueprint saved =
                    blueprintRepository.save(blueprint);

            return toResponse(saved, projectId);

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Website blueprint generation failed: "
                            + exception.getMessage(),
                    exception
            );
        }
    }

    @Transactional(readOnly = true)
    public WebsiteBlueprintResponse getBlueprint(Long projectId) {

        WebsiteBlueprint blueprint =
                blueprintRepository.findByProjectId(projectId)
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Website blueprint has not been created for project "
                                                + projectId
                                )
                        );

        return toResponse(blueprint, projectId);
    }

    private String buildBlueprintPrompt(
            Project project,
            Research research
    ) {

        return """
                You are the Website Blueprint Engine for WebForge AI.

                Your job is to transform a client's project requirements
                and completed AI research into a practical, detailed
                website blueprint.

                This blueprint will later be used by another AI system
                to generate an original React website.

                IMPORTANT RULES:

                - Use the client requirements as the primary source.
                - Use the completed AI research as planning context.
                - Do not claim that you browsed or verified websites.
                - Do not copy proprietary website content.
                - Do not reproduce another company's exact branding.
                - Create an original website strategy.
                - Make practical recommendations that can be implemented
                  with modern frontend technologies.
                - Make the page structure specific rather than generic.
                - Every requested page should have a clear purpose.
                - Every important section should have a purpose.
                - Identify reusable components.
                - Consider desktop, tablet and mobile layouts.
                - Prioritize usability, accessibility and responsive design.
                - Return ONLY valid JSON.
                - Do not return Markdown.
                - Do not wrap the JSON in code fences.

                REQUIRED JSON STRUCTURE:

                {
                  "designSystem": {
                    "visualStyle": "",
                    "colorDirection": "",
                    "typography": "",
                    "spacing": "",
                    "borderRadius": "",
                    "uiPrinciples": ""
                  },

                  "siteArchitecture": {
                    "navigation": [],
                    "footerSections": [],
                    "globalElements": []
                  },

                  "pages": [
                    {
                      "name": "",
                      "purpose": "",
                      "sections": [
                        {
                          "name": "",
                          "purpose": "",
                          "contentDirection": "",
                          "components": [],
                          "primaryAction": ""
                        }
                      ]
                    }
                  ],

                  "components": [
                    {
                      "name": "",
                      "purpose": "",
                      "reusable": true
                    }
                  ],

                  "responsiveStrategy": {
                    "desktop": "",
                    "tablet": "",
                    "mobile": ""
                  },

                  "functionalRequirements": [
                    {
                      "feature": "",
                      "description": "",
                      "priority": "HIGH"
                    }
                  ],

                  "contentStrategy": {
                    "tone": "",
                    "messaging": "",
                    "trustSignals": "",
                    "callsToAction": ""
                  },

                  "blueprintSummary": ""
                }

                =========================
                CLIENT PROJECT
                =========================

                Company name:
                %s

                Company website:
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


                =========================
                COMPLETED AI RESEARCH
                =========================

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


                =========================
                BLUEPRINT OBJECTIVE
                =========================

                Create a complete website blueprint that a frontend
                code-generation AI can directly use.

                The blueprint must answer:

                1. What should the website look like?
                2. What pages should exist?
                3. What sections should each page contain?
                4. What reusable components are required?
                5. What functionality is required?
                6. How should the website behave on different screen sizes?
                7. What content and messaging approach should be used?
                8. What should the overall website experience accomplish?

                Do not generate React code yet.
                Do not generate HTML or CSS.
                Only generate the website blueprint JSON.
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
                safe(research.getResearchSummary())
        );
    }

    private void saveBlueprintResult(
            WebsiteBlueprint blueprint,
            String aiResponse
    ) throws Exception {

        String cleanResponse =
                cleanJsonResponse(aiResponse);

        JsonNode json =
                objectMapper.readTree(cleanResponse);

        if (!json.isObject()) {
            throw new IllegalStateException(
                    "Gemini returned an invalid blueprint JSON object."
            );
        }

        blueprint.setDesignSystem(
                getJsonText(json, "designSystem")
        );

        blueprint.setSiteArchitecture(
                getJsonText(json, "siteArchitecture")
        );

        blueprint.setPageStructure(
                getJsonText(json, "pages")
        );

        blueprint.setComponents(
                getJsonText(json, "components")
        );

        blueprint.setResponsiveStrategy(
                getJsonText(json, "responsiveStrategy")
        );

        blueprint.setFunctionalRequirements(
                getJsonText(json, "functionalRequirements")
        );

        blueprint.setContentStrategy(
                getJsonText(json, "contentStrategy")
        );

        blueprint.setBlueprintSummary(
                getJsonText(json, "blueprintSummary")
        );
    }

    private WebsiteBlueprintResponse toResponse(
            WebsiteBlueprint blueprint,
            Long projectId
    ) {

        return new WebsiteBlueprintResponse(
                blueprint.getId(),
                projectId,
                blueprint.getDesignSystem(),
                blueprint.getSiteArchitecture(),
                blueprint.getPageStructure(),
                blueprint.getComponents(),
                blueprint.getResponsiveStrategy(),
                blueprint.getFunctionalRequirements(),
                blueprint.getContentStrategy(),
                blueprint.getBlueprintSummary(),
                blueprint.getCreatedAt(),
                blueprint.getUpdatedAt()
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

        /*
         * Objects and arrays are intentionally stored as JSON strings.
         * The frontend can parse them later and render them as
         * structured blueprint information.
         */
        return value.toString();
    }

    private String cleanJsonResponse(
            String response
    ) {

        if (response == null || response.isBlank()) {
            throw new IllegalStateException(
                    "Gemini returned an empty blueprint response."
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