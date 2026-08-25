package com.webforge.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.webforge.ai.GeminiService;
import com.webforge.dto.ResearchRequestResponse;
import com.webforge.dto.ResearchResponse;
import com.webforge.model.Project;
import com.webforge.model.ProjectStatus;
import com.webforge.model.Research;
import com.webforge.model.ResearchStatus;
import com.webforge.repository.ProjectRepository;
import com.webforge.repository.ResearchRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResearchService {

    private final ProjectRepository projectRepository;
    private final ResearchRepository researchRepository;
    private final GeminiService geminiService;
    private final ObjectMapper objectMapper;

    public ResearchService(
            ProjectRepository projectRepository,
            ResearchRepository researchRepository,
            GeminiService geminiService,
            ObjectMapper objectMapper
    ) {
        this.projectRepository = projectRepository;
        this.researchRepository = researchRepository;
        this.geminiService = geminiService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ResearchRequestResponse startResearch(Long projectId) {

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));

        Research research = researchRepository
                .findByProjectId(projectId)
                .orElseGet(Research::new);

        research.setProject(project);
        research.setStatus(ResearchStatus.IN_PROGRESS);

        researchRepository.save(research);

        project.setStatus(ProjectStatus.RESEARCHING);
        projectRepository.save(project);

        try {
            String prompt = buildResearchPrompt(project);

            String aiResponse = geminiService.generate(prompt);

            saveResearchResult(research, aiResponse);

            research.setStatus(ResearchStatus.COMPLETED);
            researchRepository.save(research);

            project.setStatus(ProjectStatus.RESEARCH_COMPLETED);
            projectRepository.save(project);

            return new ResearchRequestResponse(
                    "AI research completed successfully",
                    projectId
            );

        } catch (Exception exception) {

            research.setStatus(ResearchStatus.FAILED);
            research.setResearchSummary(
                    "Research failed: " + exception.getMessage()
            );

            researchRepository.save(research);

            project.setStatus(ProjectStatus.RESEARCH_PENDING);
            projectRepository.save(project);

            throw new IllegalStateException(
                    "AI research failed: " + exception.getMessage(),
                    exception
            );
        }
    }

    @Transactional(readOnly = true)
    public ResearchResponse getResearch(Long projectId) {

        Research research = researchRepository
                .findByProjectId(projectId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Research has not been created for project "
                                        + projectId
                        )
                );

        return new ResearchResponse(
                research.getId(),
                projectId,
                research.getStatus(),
                research.getCompanyOverview(),
                research.getProductsAndServices(),
                research.getTargetMarket(),
                research.getCompetitors(),
                research.getPositioning(),
                research.getDesignInsights(),
                research.getResearchSummary(),
                research.getCreatedAt(),
                research.getUpdatedAt()
        );
    }

    private String buildResearchPrompt(Project project) {

        return """
                You are the AI research engine for WebForge AI.

                Analyze the following client project information and produce
                useful website-planning research.

                IMPORTANT:
                - Base your response only on the information provided and your
                  general knowledge.
                - Do not claim that you browsed websites or verified live data.
                - Clearly distinguish reasonable analysis from factual claims.
                - Return ONLY valid JSON.
                - Do not use Markdown.
                - Do not wrap the JSON in ``` or any other formatting.

                Required JSON structure:

                {
                  "companyOverview": "Short company overview",
                  "productsAndServices": "Products and services analysis",
                  "targetMarket": "Target market and audience analysis",
                  "competitors": "Competitor and competitive landscape analysis",
                  "positioning": "Recommended positioning for the website",
                  "designInsights": "Design and UX insights",
                  "researchSummary": "Overall research summary and actionable website recommendations"
                }

                CLIENT PROJECT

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
                project.getCompetitorWebsites()
        );
    }

    private void saveResearchResult(
            Research research,
            String aiResponse
    ) throws Exception {

        String cleanResponse = cleanJsonResponse(aiResponse);

        JsonNode json = objectMapper.readTree(cleanResponse);

        research.setCompanyOverview(
                getJsonValue(json, "companyOverview")
        );

        research.setProductsAndServices(
                getJsonValue(json, "productsAndServices")
        );

        research.setTargetMarket(
                getJsonValue(json, "targetMarket")
        );

        research.setCompetitors(
                getJsonValue(json, "competitors")
        );

        research.setPositioning(
                getJsonValue(json, "positioning")
        );

        research.setDesignInsights(
                getJsonValue(json, "designInsights")
        );

        research.setResearchSummary(
                getJsonValue(json, "researchSummary")
        );
    }

    private String cleanJsonResponse(String response) {

        if (response == null || response.isBlank()) {
            throw new IllegalStateException(
                    "Gemini returned an empty response."
            );
        }

        String cleaned = response.trim();

        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7);
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3);
        }

        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length() - 3);
        }

        return cleaned.trim();
    }

    private String getJsonValue(JsonNode json, String field) {

        JsonNode value = json.get(field);

        if (value == null || value.isNull()) {
            return "";
        }

        return value.asText();
    }

    private String safe(String value) {

        return value == null || value.isBlank()
                ? "Not provided"
                : value;
    }
}