package com.webforge.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.webforge.ai.GeminiService;
import com.webforge.model.GeneratedWebsite;
import com.webforge.model.GeneratedWebsiteStatus;
import com.webforge.repository.GeneratedWebsiteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GeneratedWebsiteRepairService {

    private static final int MAX_REPAIR_ATTEMPTS = 3;

    private final GeneratedWebsiteRepository generatedWebsiteRepository;
    private final GeneratedWebsiteExportService exportService;
    private final WebsiteBuildValidationService validationService;
    private final GeminiService geminiService;
    private final ObjectMapper objectMapper;

    public GeneratedWebsiteRepairService(
            GeneratedWebsiteRepository generatedWebsiteRepository,
            GeneratedWebsiteExportService exportService,
            WebsiteBuildValidationService validationService,
            GeminiService geminiService,
            ObjectMapper objectMapper
    ) {
        this.generatedWebsiteRepository = generatedWebsiteRepository;
        this.exportService = exportService;
        this.validationService = validationService;
        this.geminiService = geminiService;
        this.objectMapper = objectMapper;
    }

    /**
     * =========================================================
     * AUTOMATIC WEBSITE REPAIR
     * =========================================================
     *
     * Flow:
     *
     * 1. Validate generated website.
     * 2. If successful -> BUILD_SUCCESS.
     * 3. If failed -> send build error + complete project to Gemini.
     * 4. Apply repaired files.
     * 5. Validate again.
     * 6. Repeat up to MAX_REPAIR_ATTEMPTS.
     */
    @Transactional
    public RepairResult repairWebsite(Long projectId) {

        GeneratedWebsite generatedWebsite =
                generatedWebsiteRepository
                        .findByProjectId(projectId)
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Website has not been generated for project "
                                                + projectId
                                )
                        );

        String lastBuildOutput = "";

        for (int attempt = 1;
             attempt <= MAX_REPAIR_ATTEMPTS;
             attempt++) {

            System.out.println(
                    "============================================"
            );

            System.out.println(
                    "[REPAIR] Project: " + projectId
                            + " | Attempt: "
                            + attempt
                            + "/"
                            + MAX_REPAIR_ATTEMPTS
            );

            /*
             * =====================================================
             * STEP 1 - VALIDATE
             * =====================================================
             */

            WebsiteBuildValidationService.BuildValidationResult
                    validationResult =
                    validationService.validateWebsite(projectId);

            if (validationResult.success()) {

                generatedWebsite.setStatus(
                        GeneratedWebsiteStatus.COMPLETED
                );

                generatedWebsite.setErrorMessage(null);

                generatedWebsiteRepository.save(
                        generatedWebsite
                );

                System.out.println(
                        "[REPAIR] BUILD_SUCCESS on attempt "
                                + attempt
                );

                return new RepairResult(
                        true,
                        "BUILD_SUCCESS",
                        attempt,
                        validationResult.output()
                );
            }

            /*
             * =====================================================
             * BUILD FAILED
             * =====================================================
             */

            lastBuildOutput =
                    validationResult.output();

            System.out.println(
                    "[REPAIR] Build failed on attempt "
                            + attempt
            );

            generatedWebsite.setStatus(
                    GeneratedWebsiteStatus.GENERATING
            );

            generatedWebsite.setErrorMessage(
                    "Website build failed on repair attempt "
                            + attempt
                            + ": "
                            + lastBuildOutput
            );

            generatedWebsiteRepository.save(
                    generatedWebsite
            );

            try {

                /*
                 * =================================================
                 * STEP 2 - CREATE REPAIR PROMPT
                 * =================================================
                 */

                String repairPrompt =
                        buildRepairPrompt(
                                generatedWebsite,
                                lastBuildOutput,
                                attempt
                        );

                System.out.println(
                        "[REPAIR] Sending repair request to Gemini..."
                );

                /*
                 * =================================================
                 * STEP 3 - GEMINI REPAIR
                 * =================================================
                 */

                String aiResponse =
                        geminiService.generate(
                                repairPrompt
                        );

                if (aiResponse == null
                        || aiResponse.isBlank()) {

                    throw new IllegalStateException(
                            "Gemini returned an empty repair response."
                    );
                }

                System.out.println(
                        "[REPAIR] Gemini response received. Length: "
                                + aiResponse.length()
                );

                /*
                 * =================================================
                 * STEP 4 - APPLY REPAIR
                 * =================================================
                 */

                applyRepairResponse(
                        generatedWebsite,
                        aiResponse
                );

                generatedWebsiteRepository.save(
                        generatedWebsite
                );

                System.out.println(
                        "[REPAIR] Repair files applied successfully."
                );

            } catch (Exception exception) {

                generatedWebsite.setStatus(
                        GeneratedWebsiteStatus.FAILED
                );

                generatedWebsite.setErrorMessage(
                        "Website repair failed on attempt "
                                + attempt
                                + ": "
                                + exception.getMessage()
                );

                generatedWebsiteRepository.save(
                        generatedWebsite
                );

                System.err.println(
                        "[REPAIR] Repair exception: "
                                + exception.getMessage()
                );

                return new RepairResult(
                        false,
                        "REPAIR_ERROR",
                        attempt,
                        exception.getMessage()
                );
            }
        }

        /*
         * =========================================================
         * ALL REPAIR ATTEMPTS FAILED
         * =========================================================
         */

        generatedWebsite.setStatus(
                GeneratedWebsiteStatus.FAILED
        );

        generatedWebsite.setErrorMessage(
                "Website could not be repaired after "
                        + MAX_REPAIR_ATTEMPTS
                        + " attempts. Last build output: "
                        + lastBuildOutput
        );

        generatedWebsiteRepository.save(
                generatedWebsite
        );

        System.err.println(
                "[REPAIR] REPAIR_FAILED after "
                        + MAX_REPAIR_ATTEMPTS
                        + " attempts."
        );

        return new RepairResult(
                false,
                "REPAIR_FAILED",
                MAX_REPAIR_ATTEMPTS,
                lastBuildOutput
        );
    }

    /**
     * =========================================================
     * GEMINI REPAIR PROMPT
     * =========================================================
     */
    private String buildRepairPrompt(
            GeneratedWebsite generatedWebsite,
            String buildError,
            int attempt
    ) {

        return """
                You are the SENIOR PRODUCTION CODE REPAIR ENGINE
                for WebForge AI.

                A generated React + TypeScript website has failed
                production build validation.

                Your responsibility is to inspect the complete
                generated website, identify the true root cause,
                repair it safely, and return the corrected files.

                =========================================================
                PRIMARY OBJECTIVE
                =========================================================

                The repaired website MUST successfully execute:

                    npm install

                followed by:

                    npm run build

                The final build MUST contain:

                    ZERO TypeScript errors
                    ZERO Vite compilation errors
                    ZERO module resolution errors
                    ZERO missing dependency errors
                    ZERO invalid imports
                    ZERO invalid JSX
                    ZERO invalid component props
                    ZERO missing local files

                Do NOT simply hide errors.

                Fix the actual root cause.

                =========================================================
                IMPORTANT: PRESERVE THE WEBSITE
                =========================================================

                This is a REPAIR operation.

                Do NOT redesign the website.

                Do NOT replace the website with a blank page.

                Do NOT remove major sections.

                Do NOT remove navigation.

                Do NOT remove forms.

                Do NOT remove animations.

                Do NOT remove responsive behavior.

                Do NOT remove important interactions.

                Preserve the existing:

                    - visual design
                    - typography
                    - color system
                    - spacing
                    - layout
                    - navigation
                    - hero section
                    - cards
                    - forms
                    - animations
                    - hover states
                    - responsive behavior
                    - pages
                    - content
                    - images
                    - footer

                whenever possible.

                Make the SMALLEST SAFE PATCH that solves the
                actual build problem.

                =========================================================
                REPAIR ATTEMPT
                =========================================================

                Current attempt:

                    %d

                =========================================================
                STEP 1 — ANALYZE THE BUILD ERROR
                =========================================================

                Carefully inspect the build output.

                Determine:

                    1. The first meaningful error.
                    2. The file causing it.
                    3. The root cause.
                    4. Any downstream errors caused by it.

                Fix the root cause first.

                Do not blindly modify every file.

                =========================================================
                STEP 2 — DEPENDENCY VALIDATION
                =========================================================

                Inspect EVERY import in the generated source code.

                Every external npm package imported by source code
                MUST exist in package.json.

                Example:

                    import { Calendar } from "lucide-react";

                requires lucide-react in package.json.

                If a required package is missing:

                    ADD IT to package.json.

                Do not remove valid functionality simply because a
                dependency was omitted.

                Do not invent package names.

                Do not add unnecessary packages.

                =========================================================
                STEP 3 — LUCIDE-REACT
                =========================================================

                The project may use lucide-react.

                Only use icons actually exported by the installed
                lucide-react version.

                NEVER invent icon names.

                NEVER assume brand/social-media logos are available.

                Do NOT use these as lucide-react icons:

                    Instagram
                    Facebook
                    Twitter
                    Github
                    GitHub
                    Linkedin
                    LinkedIn
                    Youtube
                    YouTube
                    TikTok
                    Tiktok

                If social links are required, use safe generic icons
                such as:

                    Globe
                    Mail
                    ExternalLink
                    MessageCircle
                    Share2
                    Link

                or accessible text links.

                If lucide-react is imported anywhere:

                    "lucide-react"

                MUST exist in package.json.

                =========================================================
                STEP 4 — COMPONENT PROPS
                =========================================================

                Inspect every React component.

                For every component:

                    1. Find its props interface/type.
                    2. Find every usage.
                    3. Compare required props.
                    4. Compare optional props.
                    5. Correct mismatches.
                    6. Correct obsolete props.
                    7. Correct incorrect prop names.
                    8. Preserve intended functionality.

                Example:

                    interface LightboxModalProps {
                        image: GalleryImage | null;
                        isOpen: boolean;
                        onClose: () => void;
                    }

                If usage does not provide image:

                    <LightboxModal
                        isOpen={true}
                        imageSrc={image.src}
                        imageAlt={image.alt}
                        onClose={close}
                    />

                then repair either the interface or the usage
                according to the intended component behavior.

                Do not leave TS2741 or similar prop errors.

                =========================================================
                STEP 5 — IMPORT VALIDATION
                =========================================================

                Inspect ALL imports.

                Local imports such as:

                    ./components/Header
                    ../data/mockData
                    ./pages/Home

                must reference files that actually exist.

                Check for:

                    - wrong paths
                    - wrong filename casing
                    - nonexistent components
                    - missing exports
                    - wrong default imports
                    - wrong named imports
                    - duplicate implementations
                    - obsolete imports

                Never invent a module.

                =========================================================
                STEP 6 — TYPESCRIPT
                =========================================================

                Keep strict TypeScript enabled.

                Fix:

                    TS2307
                    TS2304
                    TS2305
                    TS2322
                    TS2339
                    TS2345
                    TS2741
                    TS7006
                    TS6133

                and all other TypeScript compilation errors.

                Do NOT solve errors using:

                    // @ts-ignore

                unless absolutely unavoidable.

                Do NOT disable strict mode.

                Do NOT disable TypeScript checking.

                Do NOT change compiler settings simply to hide errors.

                =========================================================
                STEP 7 — TSCONFIG
                =========================================================

                Inspect tsconfig.json.

                Use valid TypeScript compiler options.

                Never invent compiler options.

                For example:

                    noFallthroughCasesInSwitch

                is valid.

                Do NOT use:

                    fallthroughCasesInSwitch

                Do not downgrade TypeScript merely to avoid errors.

                =========================================================
                STEP 8 — VITE
                =========================================================

                The generated project must remain Vite compatible.

                Ensure these files are internally consistent:

                    package.json
                    vite.config.ts
                    tsconfig.json
                    tsconfig.node.json
                    index.html
                    src/main.tsx
                    src/App.tsx

                The generated website is previewed under:

                    /api/projects/{projectId}/preview/

                Therefore production assets must work from a nested
                preview path.

                Prefer:

                    base: './'

                in vite.config.ts when appropriate.

                Avoid absolute production asset paths such as:

                    /assets/index.js

                Prefer relative asset paths.

                Do not break the existing preview architecture.

                =========================================================
                STEP 9 — REACT ROUTING
                =========================================================

                Preserve the existing routing architecture.

                The website may contain:

                    /
                    /about
                    /products
                    /services
                    /solutions
                    /contact
                    /gallery
                    /menu
                    /reservations
                    /customers
                    /resources

                Do not remove routes merely to fix compilation.

                If the project uses hash routing, preserve it.

                If the project uses React Router, preserve it.

                =========================================================
                STEP 10 — CSS AND DESIGN
                =========================================================

                Do not remove CSS unrelated to the build error.

                Preserve:

                    animations
                    transitions
                    hover effects
                    responsive breakpoints
                    typography
                    spacing
                    visual hierarchy
                    gradients
                    shadows
                    cards
                    buttons

                Do NOT introduce Tailwind CSS.

                Do NOT introduce a utility CSS framework.

                Do NOT rewrite the entire stylesheet.

                =========================================================
                STEP 11 — IMAGES
                =========================================================

                Preserve valid image URLs and local assets.

                Do not replace working images unnecessarily.

                Do not create broken image paths.

                Do not introduce fake missing assets.

                =========================================================
                STEP 12 — PACKAGE.JSON
                =========================================================

                If package.json must change:

                    return the COMPLETE package.json.

                Do not return a partial package.json.

                Keep dependencies minimal.

                Typical generated projects may contain:

                    react
                    react-dom
                    lucide-react

                plus only packages actually required by the website.

                =========================================================
                STEP 13 — DO NOT REMOVE FUNCTIONALITY
                =========================================================

                A successful repair means:

                    BUILDABLE
                    FUNCTIONAL
                    VISUALLY PRESERVED

                It does NOT merely mean:

                    "TypeScript stopped complaining."

                =========================================================
                STEP 14 — SECURITY
                =========================================================

                Do not create:

                    absolute filesystem paths
                    backend credentials
                    API keys
                    passwords
                    secrets
                    unsafe shell commands

                Do not introduce external services that require
                credentials.

                =========================================================
                OUTPUT FORMAT
                =========================================================

                Return ONLY valid JSON.

                Do NOT use Markdown code fences.

                Do NOT write explanations outside JSON.

                Use EXACTLY:

                {
                  "packageJson": {},
                  "files": [
                    {
                      "path": "src/example.tsx",
                      "content": "COMPLETE FILE CONTENT"
                    }
                  ],
                  "repairSummary": "Short description"
                }

                =========================================================
                FILE RULES
                =========================================================

                For every modified file:

                    - path must be relative to project root
                    - content must be COMPLETE
                    - no partial snippets
                    - no diff syntax
                    - no instructions such as "replace this line"

                Example:

                    {
                      "path": "src/components/Footer.tsx",
                      "content": "complete file content here"
                    }

                If package.json needs modification:

                    "packageJson": {
                        ...
                    }

                Otherwise:

                    "packageJson": {}

                =========================================================
                CURRENT BUILD ERROR
                =========================================================

                %s

                =========================================================
                CURRENT PACKAGE.JSON
                =========================================================

                %s

                =========================================================
                CURRENT GENERATED FILES
                =========================================================

                %s

                =========================================================
                FINAL INTERNAL CHECK
                =========================================================

                Before returning the JSON, verify:

                    [ ] package.json is valid JSON

                    [ ] Every imported npm package exists

                    [ ] lucide-react exists if imported

                    [ ] Every Lucide icon is valid

                    [ ] No invalid social-media Lucide icons

                    [ ] Every local import points to an existing file

                    [ ] Every component has compatible props

                    [ ] Every referenced variable exists

                    [ ] Every function exists

                    [ ] Every TypeScript type is valid

                    [ ] JSX is valid

                    [ ] tsconfig options are valid

                    [ ] vite.config.ts is valid

                    [ ] index.html is valid

                    [ ] src/main.tsx is valid

                    [ ] App.tsx is valid

                    [ ] Relative production assets are preserved

                    [ ] No Tailwind has been introduced

                    [ ] No paid service has been introduced

                    [ ] No unnecessary functionality has been removed

                    [ ] The project can execute npm install

                    [ ] The project can execute npm run build

                Return ONLY valid JSON.

                """.formatted(
                attempt,
                buildError,
                generatedWebsite.getPackageJson(),
                generatedWebsite.getFiles()
        );
    }

    /**
     * =========================================================
     * APPLY GEMINI REPAIR RESPONSE
     * =========================================================
     */
    private void applyRepairResponse(
            GeneratedWebsite generatedWebsite,
            String aiResponse
    ) throws Exception {

        String cleaned =
                cleanJsonResponse(aiResponse);

        JsonNode json =
                objectMapper.readTree(cleaned);

        if (!json.isObject()) {
            throw new IllegalStateException(
                    "Gemini returned an invalid repair response."
            );
        }

        JsonNode files =
                json.get("files");

        if (files == null
                || !files.isArray()
                || files.isEmpty()) {

            throw new IllegalStateException(
                    "Gemini repair response contains no files."
            );
        }

        validateFiles(files);

        /*
         * =====================================================
         * MERGE REPAIRED FILES
         * =====================================================
         *
         * Existing files are preserved.
         * Matching paths are replaced.
         * New paths are added.
         */

        JsonNode existingFiles =
                objectMapper.readTree(
                        generatedWebsite.getFiles()
                );

        ArrayNode mergedFiles =
                mergeFiles(
                        existingFiles,
                        files
                );

        generatedWebsite.setFiles(
                mergedFiles.toString()
        );

        /*
         * =====================================================
         * PACKAGE.JSON
         * =====================================================
         */

        JsonNode packageJson =
                json.get("packageJson");

        if (packageJson != null
                && !packageJson.isNull()
                && packageJson.isObject()) {

            generatedWebsite.setPackageJson(
                    packageJson.toString()
            );
        }

        /*
         * =====================================================
         * REPAIR SUMMARY
         * =====================================================
         */

        JsonNode repairSummary =
                json.get("repairSummary");

        String existingSummary =
                generatedWebsite.getGenerationSummary();

        if (repairSummary != null
                && !repairSummary.isNull()) {

            String newSummary =
                    repairSummary.asText();

            generatedWebsite.setGenerationSummary(
                    existingSummary == null
                            || existingSummary.isBlank()
                            ? newSummary
                            : existingSummary
                                    + "\n\n"
                                    + "Automatic repair: "
                                    + newSummary
            );
        }
    }

    /**
     * =========================================================
     * MERGE FILES
     * =========================================================
     */
    private ArrayNode mergeFiles(
            JsonNode existingFiles,
            JsonNode repairedFiles
    ) {

        ArrayNode result =
                objectMapper.createArrayNode();

        /*
         * Add existing files first.
         */

        if (existingFiles != null
                && existingFiles.isArray()) {

            for (JsonNode existingFile :
                    existingFiles) {

                result.add(
                        existingFile.deepCopy()
                );
            }
        }

        /*
         * Replace matching paths or add new files.
         */

        for (JsonNode repairedFile :
                repairedFiles) {

            String repairedPath =
                    repairedFile
                            .get("path")
                            .asText();

            boolean replaced = false;

            for (int i = 0;
                 i < result.size();
                 i++) {

                JsonNode existingFile =
                        result.get(i);

                JsonNode existingPath =
                        existingFile.get("path");

                if (existingPath != null
                        && existingPath.asText()
                        .equals(repairedPath)) {

                    result.set(
                            i,
                            repairedFile.deepCopy()
                    );

                    replaced = true;
                    break;
                }
            }

            if (!replaced) {

                result.add(
                        repairedFile.deepCopy()
                );
            }
        }

        return result;
    }

    /**
     * =========================================================
     * VALIDATE GEMINI FILE RESPONSE
     * =========================================================
     */
    private void validateFiles(
            JsonNode files
    ) {

        for (JsonNode file : files) {

            if (!file.isObject()) {

                throw new IllegalStateException(
                        "Gemini returned an invalid file entry."
                );
            }

            JsonNode path =
                    file.get("path");

            JsonNode content =
                    file.get("content");

            if (path == null
                    || path.asText().isBlank()) {

                throw new IllegalStateException(
                        "Gemini returned a file without a path."
                );
            }

            if (content == null) {

                throw new IllegalStateException(
                        "Gemini returned a file without content: "
                                + path.asText()
                );
            }

            String filePath =
                    path.asText().trim();

            /*
             * =================================================
             * SECURITY
             * =================================================
             */

            if (filePath.startsWith("/")
                    || filePath.startsWith("\\")
                    || filePath.contains("..")
                    || filePath.contains("\\")
                    || filePath.contains(":")) {

                throw new IllegalStateException(
                        "Unsafe repaired file path: "
                                + filePath
                );
            }

            /*
             * Do not allow empty source files.
             */

            if (content.isTextual()
                    && content.asText().isBlank()
                    && !filePath.endsWith(".json")) {

                throw new IllegalStateException(
                        "Gemini returned empty content for file: "
                                + filePath
                );
            }
        }
    }

    /**
     * =========================================================
     * CLEAN GEMINI JSON RESPONSE
     * =========================================================
     */
    private String cleanJsonResponse(
            String response
    ) {

        if (response == null
                || response.isBlank()) {

            throw new IllegalStateException(
                    "Gemini returned an empty repair response."
            );
        }

        String cleaned =
                response.trim();

        /*
         * Remove Markdown JSON fences.
         */

        if (cleaned.startsWith("```json")) {

            cleaned =
                    cleaned.substring(7);

        } else if (cleaned.startsWith("```")) {

            cleaned =
                    cleaned.substring(3);
        }

        if (cleaned.endsWith("```")) {

            cleaned =
                    cleaned.substring(
                            0,
                            cleaned.length() - 3
                    );
        }

        cleaned =
                cleaned.trim();

        /*
         * Gemini sometimes places explanatory text
         * before the JSON object.
         */

        int firstBrace =
                cleaned.indexOf('{');

        int lastBrace =
                cleaned.lastIndexOf('}');

        if (firstBrace >= 0
                && lastBrace > firstBrace) {

            cleaned =
                    cleaned.substring(
                            firstBrace,
                            lastBrace + 1
                    );
        }

        return cleaned.trim();
    }

    /**
     * =========================================================
     * REPAIR RESULT
     * =========================================================
     */
    public record RepairResult(
            boolean success,
            String status,
            int attempts,
            String output
    ) {
    }
}