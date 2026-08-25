package com.webforge.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.webforge.dto.WebsiteExportResponse;
import com.webforge.model.GeneratedWebsite;
import com.webforge.repository.GeneratedWebsiteRepository;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
public class GeneratedWebsiteExportService {

    private final GeneratedWebsiteRepository generatedWebsiteRepository;
    private final ObjectMapper objectMapper;

    /*
     * Generated websites are stored outside the main WebForge project.
     *
     * Example:
     *
     * C:\Users\WELCOME\Documents\webforge-generated\project-7
     */
    private final Path baseDirectory = Paths.get(
            System.getProperty("user.home"),
            "Documents",
            "webforge-generated"
    ).toAbsolutePath().normalize();

    public GeneratedWebsiteExportService(
            GeneratedWebsiteRepository generatedWebsiteRepository,
            ObjectMapper objectMapper
    ) {
        this.generatedWebsiteRepository = generatedWebsiteRepository;
        this.objectMapper = objectMapper;
    }

    /*
     * =========================================================
     * EXISTING WEBSITE EXPORT
     * =========================================================
     *
     * IMPORTANT:
     * This method intentionally continues returning String.
     *
     * WebsiteBuildService already depends on this return type.
     * Keeping it unchanged prevents the existing build pipeline
     * from breaking.
     */
    public String exportWebsite(Long projectId) {

        GeneratedWebsite generatedWebsite =
                getGeneratedWebsite(projectId);

        if (generatedWebsite.getFiles() == null
                || generatedWebsite.getFiles().isBlank()) {

            throw new IllegalStateException(
                    "Generated website contains no files."
            );
        }

        try {

            JsonNode files =
                    objectMapper.readTree(
                            generatedWebsite.getFiles()
                    );

            if (!files.isArray() || files.isEmpty()) {

                throw new IllegalStateException(
                        "Generated website file list is empty."
                );
            }

            Path projectDirectory =
                    getProjectDirectory(projectId);

            Files.createDirectories(projectDirectory);

            int exportedFiles = 0;

            for (JsonNode file : files) {

                if (!file.isObject()) {

                    throw new IllegalStateException(
                            "Invalid generated file entry."
                    );
                }

                JsonNode pathNode =
                        file.get("path");

                JsonNode contentNode =
                        file.get("content");

                if (pathNode == null
                        || pathNode.asText().isBlank()) {

                    throw new IllegalStateException(
                            "Generated file has no path."
                    );
                }

                if (contentNode == null) {

                    throw new IllegalStateException(
                            "Generated file has no content: "
                                    + pathNode.asText()
                    );
                }

                String relativePath =
                        pathNode.asText().trim();

                validateRelativePath(relativePath);

                Path targetFile =
                        projectDirectory
                                .resolve(relativePath)
                                .normalize();

                /*
                 * Final protection against path traversal.
                 */
                if (!targetFile.startsWith(
                        projectDirectory
                )) {

                    throw new IllegalStateException(
                            "Generated file escapes project directory: "
                                    + relativePath
                    );
                }

                Path parentDirectory =
                        targetFile.getParent();

                if (parentDirectory != null) {

                    Files.createDirectories(
                            parentDirectory
                    );
                }

                Files.writeString(
                        targetFile,
                        contentNode.asText(),
                        StandardCharsets.UTF_8
                );

                exportedFiles++;
            }

            /*
             * package.json is stored separately in the database.
             *
             * If it was not included in the generated file list,
             * create it from the stored packageJson value.
             */
            Path packageJson =
                    projectDirectory.resolve(
                            "package.json"
                    );

            if (!Files.exists(packageJson)
                    && generatedWebsite.getPackageJson() != null
                    && !generatedWebsite.getPackageJson().isBlank()) {

                JsonNode packageJsonNode =
                        objectMapper.readTree(
                                generatedWebsite.getPackageJson()
                        );

                String formattedPackageJson =
                        objectMapper
                                .writerWithDefaultPrettyPrinter()
                                .writeValueAsString(
                                        packageJsonNode
                                );

                Files.writeString(
                        packageJson,
                        formattedPackageJson,
                        StandardCharsets.UTF_8
                );

                exportedFiles++;
            }

            return """
                    Website exported successfully.

                    Project ID: %d
                    Files exported: %d
                    Location: %s
                    """.formatted(
                    projectId,
                    exportedFiles,
                    projectDirectory
            );

        } catch (IOException exception) {

            throw new IllegalStateException(
                    "Failed to export generated website: "
                            + exception.getMessage(),
                    exception
            );
        }
    }

    /*
     * =========================================================
     * STRUCTURED EXPORT INFORMATION
     * =========================================================
     *
     * This method is for the WebForge frontend.
     *
     * It keeps the existing exportWebsite() method untouched
     * while returning structured information to the UI.
     */
    public WebsiteExportResponse exportWebsiteDetails(
            Long projectId
    ) {

        exportWebsite(projectId);

        Path projectDirectory =
                getProjectDirectory(projectId);

        int filesExported;

        try {

            filesExported = (int) Files.walk(projectDirectory)
                    .filter(Files::isRegularFile)
                    .count();

        } catch (IOException exception) {

            throw new IllegalStateException(
                    "Unable to count exported website files.",
                    exception
            );
        }

        return new WebsiteExportResponse(
                true,
                projectId,
                filesExported,
                projectDirectory.toString(),
                "/api/projects/"
                        + projectId
                        + "/preview/"
        );
    }

    /*
     * =========================================================
     * CREATE WEBSITE ZIP
     * =========================================================
     *
     * Creates:
     *
     * C:\Users\WELCOME\Documents\webforge-generated\
     * project-7.zip
     */
    public Path createZip(Long projectId) {

        Path projectDirectory =
                getProjectDirectory(projectId);

        /*
         * If the project has not yet been exported to the
         * filesystem, export it first.
         */
        if (!Files.exists(projectDirectory)
                || !Files.isDirectory(projectDirectory)) {

            exportWebsite(projectId);
        }

        if (!Files.exists(projectDirectory)
                || !Files.isDirectory(projectDirectory)) {

            throw new IllegalStateException(
                    "Generated website directory does not exist."
            );
        }

        Path zipFile =
                baseDirectory
                        .resolve(
                                "project-" + projectId + ".zip"
                        )
                        .normalize();

        /*
         * Safety check.
         */
        if (!zipFile.startsWith(baseDirectory)) {

            throw new IllegalStateException(
                    "Unsafe ZIP destination."
            );
        }

        try (
                OutputStream outputStream =
                        Files.newOutputStream(zipFile);

                ZipOutputStream zipOutputStream =
                        new ZipOutputStream(
                                outputStream
                        )
        ) {

            Files.walk(projectDirectory)
                    .filter(Files::isRegularFile)
                    .forEach(file -> {

                        try {

                            String entryName =
                                    projectDirectory
                                            .relativize(file)
                                            .toString()
                                            .replace(
                                                    "\\",
                                                    "/"
                                            );

                            /*
                             * Validate ZIP entry name as an
                             * additional security measure.
                             */
                            if (entryName.contains("..")
                                    || entryName.startsWith("/")
                                    || entryName.startsWith("\\")) {

                                throw new IllegalStateException(
                                        "Unsafe ZIP entry: "
                                                + entryName
                                );
                            }

                            ZipEntry zipEntry =
                                    new ZipEntry(
                                            entryName
                                    );

                            zipOutputStream.putNextEntry(
                                    zipEntry
                            );

                            Files.copy(
                                    file,
                                    zipOutputStream
                            );

                            zipOutputStream.closeEntry();

                        } catch (IOException exception) {

                            throw new RuntimeException(
                                    "Failed to add file to ZIP: "
                                            + file,
                                    exception
                            );
                        }
                    });

        } catch (IOException exception) {

            throw new IllegalStateException(
                    "Failed to create website ZIP: "
                            + exception.getMessage(),
                    exception
            );
        }

        return zipFile;
    }

    /*
     * =========================================================
     * GET GENERATED WEBSITE
     * =========================================================
     */
    private GeneratedWebsite getGeneratedWebsite(
            Long projectId
    ) {

        return generatedWebsiteRepository
                .findByProjectId(projectId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Website has not been generated for project "
                                        + projectId
                        )
                );
    }

    /*
     * =========================================================
     * GET PROJECT DIRECTORY
     * =========================================================
     */
    private Path getProjectDirectory(
            Long projectId
    ) {

        Path projectDirectory =
                baseDirectory
                        .resolve(
                                "project-" + projectId
                        )
                        .normalize();

        /*
         * Security check:
         *
         * projectDirectory must always remain inside
         * webforge-generated.
         */
        if (!projectDirectory.startsWith(
                baseDirectory
        )) {

            throw new IllegalStateException(
                    "Unsafe generated website directory."
            );
        }

        return projectDirectory;
    }

    /*
     * =========================================================
     * VALIDATE GENERATED FILE PATH
     * =========================================================
     */
    private void validateRelativePath(
            String relativePath
    ) {

        if (relativePath.startsWith("/")
                || relativePath.startsWith("\\")
                || relativePath.contains("..")
                || relativePath.contains("\\\\")) {

            throw new IllegalStateException(
                    "Unsafe generated file path: "
                            + relativePath
            );
        }
    }
}