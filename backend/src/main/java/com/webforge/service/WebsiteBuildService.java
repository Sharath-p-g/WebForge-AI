package com.webforge.service;

import com.webforge.dto.GeneratedWebsiteResponse;
import com.webforge.dto.ResearchRequestResponse;
import com.webforge.dto.WebsiteBlueprintResponse;
import com.webforge.dto.WebsiteSpecificationResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class WebsiteBuildService {

    private static final Logger logger =
            LoggerFactory.getLogger(WebsiteBuildService.class);

    private final ResearchService researchService;
    private final BlueprintService blueprintService;
    private final WebsiteGenerationService websiteGenerationService;
    private final GeneratedWebsiteService generatedWebsiteService;
    private final GeneratedWebsiteExportService generatedWebsiteExportService;
    private final WebsiteBuildValidationService websiteBuildValidationService;
    private final GeneratedWebsiteRepairService generatedWebsiteRepairService;

    public WebsiteBuildService(
            ResearchService researchService,
            BlueprintService blueprintService,
            WebsiteGenerationService websiteGenerationService,
            GeneratedWebsiteService generatedWebsiteService,
            GeneratedWebsiteExportService generatedWebsiteExportService,
            WebsiteBuildValidationService websiteBuildValidationService,
            GeneratedWebsiteRepairService generatedWebsiteRepairService
    ) {
        this.researchService = researchService;
        this.blueprintService = blueprintService;
        this.websiteGenerationService = websiteGenerationService;
        this.generatedWebsiteService = generatedWebsiteService;
        this.generatedWebsiteExportService = generatedWebsiteExportService;
        this.websiteBuildValidationService = websiteBuildValidationService;
        this.generatedWebsiteRepairService = generatedWebsiteRepairService;
    }

    public WebsiteBuildResult buildWebsite(Long projectId) {

        logger.info("============================================");
        logger.info("[BUILD] Starting complete website build");
        logger.info("[BUILD] Project ID: {}", projectId);
        logger.info("============================================");

        try {

            // ============================================
            // STEP 1 — AI RESEARCH
            // ============================================

            logger.info("[BUILD] STEP 1/7 - Starting AI research...");

            ResearchRequestResponse research =
                    researchService.startResearch(projectId);

            logger.info("[BUILD] STEP 1/7 - Research completed successfully.");


            // ============================================
            // STEP 2 — WEBSITE BLUEPRINT
            // ============================================

            logger.info("[BUILD] STEP 2/7 - Starting website blueprint...");

            WebsiteBlueprintResponse blueprint =
                    blueprintService.generateBlueprint(projectId);

            logger.info("[BUILD] STEP 2/7 - Blueprint completed successfully.");


            // ============================================
            // STEP 3 — WEBSITE SPECIFICATION
            // ============================================

            logger.info("[BUILD] STEP 3/7 - Starting website specification...");

            WebsiteSpecificationResponse specification =
                    websiteGenerationService
                            .generateWebsiteSpecification(projectId);

            logger.info("[BUILD] STEP 3/7 - Website specification completed successfully.");


            // ============================================
            // STEP 4 — GENERATE WEBSITE
            // ============================================

            logger.info("[BUILD] STEP 4/7 - Starting website generation...");

            GeneratedWebsiteResponse website =
                    generatedWebsiteService
                            .generateWebsite(projectId);

            logger.info("[BUILD] STEP 4/7 - Website generation completed successfully.");


            // ============================================
            // STEP 5 — EXPORT WEBSITE
            // ============================================

            logger.info("[BUILD] STEP 5/7 - Starting website export...");

            String exportResult =
                    generatedWebsiteExportService
                            .exportWebsite(projectId);

            logger.info("[BUILD] STEP 5/7 - Website export completed successfully.");
            logger.info("[BUILD] Export result: {}", exportResult);


            // ============================================
            // STEP 6 — BUILD VALIDATION
            // ============================================

            logger.info("[BUILD] STEP 6/7 - Starting website build validation...");

            WebsiteBuildValidationService.BuildValidationResult validation =
                    websiteBuildValidationService
                            .validateWebsite(projectId);

            logger.info(
                    "[BUILD] STEP 6/7 - Validation completed. Success: {}",
                    validation.success()
            );


            // ============================================
            // STEP 7 — AI REPAIR IF BUILD FAILED
            // ============================================

            GeneratedWebsiteRepairService.RepairResult repairResult = null;

            if (!validation.success()) {

                logger.warn(
                        "[BUILD] Initial validation FAILED for project {}.",
                        projectId
                );

                logger.info(
                        "[BUILD] STEP 7/7 - Starting AI automatic repair..."
                );

                repairResult =
                        generatedWebsiteRepairService
                                .repairWebsite(projectId);

                logger.info(
                        "[BUILD] STEP 7/7 - AI repair finished. Success: {}",
                        repairResult.success()
                );

                if (repairResult.success()) {

                    logger.info(
                            "[BUILD] ============================================"
                    );
                    logger.info(
                            "[BUILD] BUILD SUCCESSFUL AFTER AI REPAIR"
                    );
                    logger.info(
                            "[BUILD] Project ID: {}",
                            projectId
                    );
                    logger.info(
                            "[BUILD] ============================================"
                    );

                    return new WebsiteBuildResult(
                            true,
                            "BUILD_SUCCESS",
                            projectId,
                            research,
                            blueprint,
                            specification,
                            website,
                            exportResult,
                            validation,
                            repairResult,
                            null
                    );
                }

                logger.error(
                        "[BUILD] AI repair failed for project {}.",
                        projectId
                );

                return new WebsiteBuildResult(
                        false,
                        "BUILD_FAILED",
                        projectId,
                        research,
                        blueprint,
                        specification,
                        website,
                        exportResult,
                        validation,
                        repairResult,
                        "Website could not be repaired successfully."
                );
            }


            // ============================================
            // BUILD SUCCESS WITHOUT REPAIR
            // ============================================

            logger.info("============================================");
            logger.info("[BUILD] BUILD SUCCESSFUL");
            logger.info("[BUILD] Project ID: {}", projectId);
            logger.info("============================================");

            return new WebsiteBuildResult(
                    true,
                    "BUILD_SUCCESS",
                    projectId,
                    research,
                    blueprint,
                    specification,
                    website,
                    exportResult,
                    validation,
                    null,
                    null
            );

        } catch (Exception exception) {

            logger.error(
                    "============================================"
            );

            logger.error(
                    "[BUILD] BUILD FAILED"
            );

            logger.error(
                    "[BUILD] Project ID: {}",
                    projectId
            );

            logger.error(
                    "[BUILD] Error: {}",
                    exception.getMessage()
            );

            logger.error(
                    "[BUILD] Exception details:",
                    exception
            );

            logger.error(
                    "============================================"
            );

            return new WebsiteBuildResult(
                    false,
                    "BUILD_FAILED",
                    projectId,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    exception.getMessage()
            );
        }
    }


    // ================================================
    // RESULT OBJECT
    // ================================================

    public record WebsiteBuildResult(
            boolean success,
            String status,
            Long projectId,

            ResearchRequestResponse research,

            WebsiteBlueprintResponse blueprint,

            WebsiteSpecificationResponse specification,

            GeneratedWebsiteResponse website,

            String exportResult,

            WebsiteBuildValidationService.BuildValidationResult validation,

            GeneratedWebsiteRepairService.RepairResult repair,

            String errorMessage
    ) {
    }
}