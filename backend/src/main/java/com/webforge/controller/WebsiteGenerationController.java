package com.webforge.controller;

import com.webforge.dto.GeneratedWebsiteResponse;
import com.webforge.dto.WebsiteExportResponse;
import com.webforge.dto.WebsiteSpecificationResponse;
import com.webforge.service.GeneratedWebsiteExportService;
import com.webforge.service.GeneratedWebsiteService;
import com.webforge.service.WebsiteBuildService;
import com.webforge.service.WebsiteBuildValidationService;
import com.webforge.service.WebsiteGenerationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects")
public class WebsiteGenerationController {

    private final WebsiteGenerationService websiteGenerationService;
    private final GeneratedWebsiteService generatedWebsiteService;
    private final GeneratedWebsiteExportService generatedWebsiteExportService;
    private final WebsiteBuildValidationService websiteBuildValidationService;
    private final WebsiteBuildService websiteBuildService;

    public WebsiteGenerationController(
            WebsiteGenerationService websiteGenerationService,
            GeneratedWebsiteService generatedWebsiteService,
            GeneratedWebsiteExportService generatedWebsiteExportService,
            WebsiteBuildValidationService websiteBuildValidationService,
            WebsiteBuildService websiteBuildService
    ) {
        this.websiteGenerationService = websiteGenerationService;
        this.generatedWebsiteService = generatedWebsiteService;
        this.generatedWebsiteExportService = generatedWebsiteExportService;
        this.websiteBuildValidationService = websiteBuildValidationService;
        this.websiteBuildService = websiteBuildService;
    }

    // =========================================================
    // ONE-CLICK COMPLETE WEBSITE BUILD
    // =========================================================

    @PostMapping("/{id}/build")
    public ResponseEntity<WebsiteBuildService.WebsiteBuildResult> buildWebsite(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                websiteBuildService.buildWebsite(id)
        );
    }

    // =========================================================
    // WEBSITE SPECIFICATION
    // =========================================================

    @PostMapping("/{id}/website-specification")
    public ResponseEntity<WebsiteSpecificationResponse>
    generateWebsiteSpecification(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                websiteGenerationService
                        .generateWebsiteSpecification(id)
        );
    }

    @GetMapping("/{id}/website-specification")
    public ResponseEntity<WebsiteSpecificationResponse>
    getWebsiteSpecification(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                websiteGenerationService
                        .getWebsiteSpecification(id)
        );
    }

    // =========================================================
    // GENERATE WEBSITE
    // =========================================================

    @PostMapping("/{id}/generate-website")
    public ResponseEntity<GeneratedWebsiteResponse>
    generateWebsite(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                generatedWebsiteService
                        .generateWebsite(id)
        );
    }

    // =========================================================
    // GET GENERATED WEBSITE
    // =========================================================

    @GetMapping("/{id}/generated-website")
    public ResponseEntity<GeneratedWebsiteResponse>
    getGeneratedWebsite(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                generatedWebsiteService
                        .getGeneratedWebsite(id)
        );
    }

    // =========================================================
    // EXPORT WEBSITE
    // =========================================================

    @PostMapping("/{id}/generated-website/export")
    public ResponseEntity<WebsiteExportResponse>
    exportGeneratedWebsite(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                generatedWebsiteExportService
                        .exportWebsiteDetails(id)
        );
    }

    // =========================================================
    // VALIDATE WEBSITE
    // =========================================================

    @PostMapping("/{id}/validate-website")
    public ResponseEntity<WebsiteBuildValidationService.BuildValidationResult>
    validateWebsite(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                websiteBuildValidationService
                        .validateWebsite(id)
        );
    }
}