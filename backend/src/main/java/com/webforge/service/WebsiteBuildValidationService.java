package com.webforge.service;

import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

@Service
public class WebsiteBuildValidationService {

    private final GeneratedWebsiteExportService exportService;

    private final Path baseDirectory = Paths.get(
            System.getProperty("user.home"),
            "Documents",
            "webforge-generated"
    ).toAbsolutePath().normalize();

    public WebsiteBuildValidationService(
            GeneratedWebsiteExportService exportService
    ) {
        this.exportService = exportService;
    }

    public BuildValidationResult validateWebsite(Long projectId) {

        /*
         * First make sure the generated website exists on disk.
         */
        exportService.exportWebsite(projectId);

        Path projectDirectory = baseDirectory
                .resolve("project-" + projectId)
                .normalize();

        if (!projectDirectory.startsWith(baseDirectory)) {
            throw new IllegalStateException(
                    "Unsafe project directory."
            );
        }

        if (!Files.exists(projectDirectory)) {
            throw new IllegalStateException(
                    "Generated website directory does not exist: "
                            + projectDirectory
            );
        }

        if (!Files.exists(
                projectDirectory.resolve("package.json")
        )) {
            throw new IllegalStateException(
                    "Generated website does not contain package.json."
            );
        }

        try {

            /*
             * Install dependencies.
             */
            CommandResult installResult = runCommand(
                    projectDirectory,
                    "npm.cmd",
                    "install"
            );

            if (installResult.exitCode() != 0) {

                return new BuildValidationResult(
                        false,
                        "DEPENDENCY_INSTALL_FAILED",
                        installResult.output(),
                        projectDirectory.toString()
                );
            }

            /*
             * Build the generated website.
             */
            CommandResult buildResult = runCommand(
                    projectDirectory,
                    "npm.cmd",
                    "run",
                    "build"
            );

            if (buildResult.exitCode() == 0) {

                return new BuildValidationResult(
                        true,
                        "BUILD_SUCCESS",
                        buildResult.output(),
                        projectDirectory.toString()
                );
            }

            return new BuildValidationResult(
                    false,
                    "BUILD_FAILED",
                    buildResult.output(),
                    projectDirectory.toString()
            );

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            return new BuildValidationResult(
                    false,
                    "VALIDATION_INTERRUPTED",
                    exception.getMessage(),
                    projectDirectory.toString()
            );

        } catch (IOException exception) {

            return new BuildValidationResult(
                    false,
                    "VALIDATION_ERROR",
                    exception.getMessage(),
                    projectDirectory.toString()
            );
        }
    }

    private CommandResult runCommand(
            Path workingDirectory,
            String... command
    ) throws IOException, InterruptedException {

        ProcessBuilder processBuilder =
                new ProcessBuilder(command);

        processBuilder
                .directory(workingDirectory.toFile());

        processBuilder
                .redirectErrorStream(true);

        Process process =
                processBuilder.start();

        StringBuilder output =
                new StringBuilder();

        try (BufferedReader reader =
                     new BufferedReader(
                             new InputStreamReader(
                                     process.getInputStream(),
                                     StandardCharsets.UTF_8
                             )
                     )) {

            String line;

            while ((line = reader.readLine()) != null) {
                output.append(line)
                        .append(System.lineSeparator());
            }
        }

        boolean finished =
                process.waitFor(
                        5,
                        TimeUnit.MINUTES
                );

        if (!finished) {

            process.destroyForcibly();

            return new CommandResult(
                    -1,
                    output + "\nCommand timed out."
            );
        }

        return new CommandResult(
                process.exitValue(),
                output.toString()
        );
    }

    public record BuildValidationResult(
            boolean success,
            String status,
            String output,
            String projectDirectory
    ) {
    }

    private record CommandResult(
            int exitCode,
            String output
    ) {
    }
}