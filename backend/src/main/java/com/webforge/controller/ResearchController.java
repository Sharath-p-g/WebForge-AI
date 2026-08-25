package com.webforge.controller;

import com.webforge.dto.ResearchRequestResponse;
import com.webforge.dto.ResearchResponse;
import com.webforge.service.ResearchService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects")
public class ResearchController {

    private final ResearchService researchService;

    public ResearchController(ResearchService researchService) {
        this.researchService = researchService;
    }

    @PostMapping("/{id}/research")
    public ResponseEntity<ResearchRequestResponse> startResearch(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                researchService.startResearch(id)
        );
    }

    @GetMapping("/{id}/research")
    public ResponseEntity<ResearchResponse> getResearch(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                researchService.getResearch(id)
        );
    }
}