package com.webforge.ai;

import com.google.genai.Client;
import com.google.genai.types.GenerateContentResponse;
import org.springframework.stereotype.Service;

@Service
public class GeminiService {

    private final Client client;

    public GeminiService() {
        String apiKey = System.getenv("GEMINI_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "GEMINI_API_KEY environment variable is not configured."
            );
        }

        this.client = Client.builder()
                .apiKey(apiKey)
                .build();
    }

    public String generate(String prompt) {
        GenerateContentResponse response = client.models.generateContent(
                "gemini-3.5-flash-lite",
                prompt,
                null
        );

        return response.text();
    }
}