package com.webforge.controller;

import com.webforge.dto.WebsiteBlueprintResponse;
import com.webforge.service.BlueprintService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects")
public class BlueprintController {

    private final BlueprintService blueprintService;

    public BlueprintController(
            BlueprintService blueprintService
    ) {
        this.blueprintService = blueprintService;
    }

    @PostMapping("/{id}/blueprint")
    public ResponseEntity<WebsiteBlueprintResponse> generateBlueprint(
            @PathVariable Long id
    ) {

        return ResponseEntity.ok(
                blueprintService.generateBlueprint(id)
        );
    }

    @GetMapping("/{id}/blueprint")
    public ResponseEntity<WebsiteBlueprintResponse> getBlueprint(
            @PathVariable Long id
    ) {

        return ResponseEntity.ok(
                blueprintService.getBlueprint(id)
        );
    }
}