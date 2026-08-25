package com.webforge.ai;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GeminiTestController {

    private final GeminiService geminiService;

    public GeminiTestController(GeminiService geminiService) {
        this.geminiService = geminiService;
    }

    @GetMapping("/api/ai/test")
    public ResponseEntity<String> testGemini() {
        try {
            String result = geminiService.generate(
                    "Reply with exactly: WebForge Gemini connection successful."
            );

            return ResponseEntity.ok(result);

        } catch (Exception e) {
            e.printStackTrace();

            return ResponseEntity.internalServerError().body(
                    "GEMINI ERROR: " +
                    e.getClass().getName() +
                    " | " +
                    e.getMessage()
            );
        }
    }
}