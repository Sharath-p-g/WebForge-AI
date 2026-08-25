package com.webforge.dto;

public record WebsiteExportResponse(
        boolean success,
        Long projectId,
        int filesExported,
        String projectDirectory,
        String previewUrl
) {
}