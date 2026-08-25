package com.webforge.controller;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@RestController
@RequestMapping("/api/projects")
public class WebsitePreviewController {

    private final Path baseDirectory = Paths.get(
            System.getProperty("user.home"),
            "Documents",
            "webforge-generated"
    ).toAbsolutePath().normalize();

    @GetMapping({
            "/{id}/preview",
            "/{id}/preview/",
            "/{id}/preview/{*path}"
    })
    public ResponseEntity<Resource> previewWebsite(
            @PathVariable Long id,
            @PathVariable(required = false) String path
    ) {

        /*
         * =====================================================
         * PROJECT DIRECTORY
         * =====================================================
         */

        Path projectDirectory = baseDirectory
                .resolve("project-" + id)
                .normalize();

        if (!projectDirectory.startsWith(baseDirectory)) {
            return ResponseEntity.badRequest().build();
        }

        /*
         * =====================================================
         * PRODUCTION BUILD DIRECTORY
         * =====================================================
         */

        Path distDirectory = projectDirectory
                .resolve("dist")
                .normalize();

        if (!distDirectory.startsWith(projectDirectory)) {
            return ResponseEntity.badRequest().build();
        }

        if (!Files.exists(distDirectory)
                || !Files.isDirectory(distDirectory)) {

            return ResponseEntity.notFound().build();
        }

        /*
         * =====================================================
         * REQUESTED PATH
         * =====================================================
         */

        String requestedPath =
                path == null
                        ? ""
                        : path.trim();

        /*
         * Spring may provide a leading slash for
         * a catch-all path variable.
         *
         * Remove it before Path.resolve().
         */
        while (requestedPath.startsWith("/")
                || requestedPath.startsWith("\\")) {

            requestedPath = requestedPath.substring(1);
        }

        /*
         * Normalize Windows separators.
         */
        requestedPath =
                requestedPath.replace('\\', '/');

        System.out.println(
                "PREVIEW DEBUG -> project="
                        + id
                        + ", path=["
                        + path
                        + "], normalizedPath=["
                        + requestedPath
                        + "]"
        );

        /*
         * =====================================================
         * MAIN PAGE
         * =====================================================
         */

        if (requestedPath.isBlank()) {

            Path indexFile =
                    distDirectory
                            .resolve("index.html")
                            .normalize();

            if (!indexFile.startsWith(distDirectory)) {
                return ResponseEntity.badRequest().build();
            }

            if (!Files.exists(indexFile)
                    || !Files.isRegularFile(indexFile)) {

                return ResponseEntity.notFound().build();
            }

            return serveFile(indexFile);
        }

        /*
         * =====================================================
         * STATIC FILE
         * =====================================================
         */

        Path requestedFile =
                distDirectory
                        .resolve(requestedPath)
                        .normalize();

        /*
         * Final path-traversal protection.
         *
         * This is the important security check.
         */
        if (!requestedFile.startsWith(distDirectory)) {
            return ResponseEntity.badRequest().build();
        }

        /*
         * If the requested file actually exists,
         * serve it.
         *
         * Examples:
         *
         * assets/index.js
         * assets/index.css
         * favicon.ico
         */
        if (Files.exists(requestedFile)
                && Files.isRegularFile(requestedFile)) {

            return serveFile(requestedFile);
        }

        /*
         * =====================================================
         * SPA FALLBACK
         * =====================================================
         *
         * React handles routes such as:
         *
         * /about
         * /products
         * /solutions
         * /ai
         * /customers
         * /resources
         * /contact
         *
         * Therefore return index.html when the
         * requested path is not a physical file.
         */

        Path indexFile =
                distDirectory
                        .resolve("index.html")
                        .normalize();

        if (!indexFile.startsWith(distDirectory)) {
            return ResponseEntity.badRequest().build();
        }

        if (!Files.exists(indexFile)
                || !Files.isRegularFile(indexFile)) {

            return ResponseEntity.notFound().build();
        }

        return serveFile(indexFile);
    }

    /*
     * =========================================================
     * SERVE FILE
     * =========================================================
     */

    private ResponseEntity<Resource> serveFile(Path file) {

        Resource resource =
                new FileSystemResource(file);

        MediaType mediaType =
                resolveMediaType(file);

        return ResponseEntity
                .ok()
                .contentType(mediaType)
                .body(resource);
    }

    /*
     * =========================================================
     * CONTENT TYPE
     * =========================================================
     */

    private MediaType resolveMediaType(Path file) {

        String fileName =
                file.getFileName()
                        .toString()
                        .toLowerCase();

        if (fileName.endsWith(".html")) {
            return MediaType.TEXT_HTML;
        }

        if (fileName.endsWith(".css")) {
            return MediaType.valueOf("text/css");
        }

        if (fileName.endsWith(".js")) {
            return MediaType.valueOf(
                    "application/javascript"
            );
        }

        if (fileName.endsWith(".json")) {
            return MediaType.APPLICATION_JSON;
        }

        if (fileName.endsWith(".svg")) {
            return MediaType.valueOf(
                    "image/svg+xml"
            );
        }

        if (fileName.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        }

        if (fileName.endsWith(".jpg")
                || fileName.endsWith(".jpeg")) {

            return MediaType.IMAGE_JPEG;
        }

        if (fileName.endsWith(".gif")) {
            return MediaType.IMAGE_GIF;
        }

        if (fileName.endsWith(".webp")) {
            return MediaType.valueOf(
                    "image/webp"
            );
        }

        if (fileName.endsWith(".ico")) {
            return MediaType.valueOf(
                    "image/x-icon"
            );
        }

        if (fileName.endsWith(".woff")) {
            return MediaType.valueOf(
                    "font/woff"
            );
        }

        if (fileName.endsWith(".woff2")) {
            return MediaType.valueOf(
                    "font/woff2"
            );
        }

        if (fileName.endsWith(".ttf")) {
            return MediaType.valueOf(
                    "font/ttf"
            );
        }

        return MediaType.APPLICATION_OCTET_STREAM;
    }
}