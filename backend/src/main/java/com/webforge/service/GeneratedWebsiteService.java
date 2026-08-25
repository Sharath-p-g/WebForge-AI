package com.webforge.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.webforge.ai.GeminiService;
import com.webforge.dto.GeneratedWebsiteResponse;
import com.webforge.model.GeneratedWebsite;
import com.webforge.model.GeneratedWebsiteStatus;
import com.webforge.model.Project;
import com.webforge.model.Research;
import com.webforge.model.WebsiteBlueprint;
import com.webforge.model.WebsiteSpecification;
import com.webforge.repository.GeneratedWebsiteRepository;
import com.webforge.repository.ProjectRepository;
import com.webforge.repository.ResearchRepository;
import com.webforge.repository.WebsiteBlueprintRepository;
import com.webforge.repository.WebsiteSpecificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class GeneratedWebsiteService {

    private static final Logger logger =
            LoggerFactory.getLogger(GeneratedWebsiteService.class);

    /*
     * =========================================================
     * SAFE / KNOWN LUCIDE ICONS
     * =========================================================
     *
     * These are intentionally generic icons.
     *
     * Social-media brand names such as Instagram, Facebook,
     * Twitter, Github and Youtube must NOT be assumed to be
     * exported by lucide-react.
     */
    private static final Set<String> SAFE_LUCIDE_ICONS = Set.of(
            "Activity",
            "AlertCircle",
            "AlertTriangle",
            "ArrowDown",
            "ArrowLeft",
            "ArrowRight",
            "ArrowUp",
            "Award",
            "Bell",
            "Book",
            "Bookmark",
            "Briefcase",
            "Calendar",
            "Camera",
            "Check",
            "CheckCircle",
            "ChevronDown",
            "ChevronLeft",
            "ChevronRight",
            "ChevronUp",
            "Clock",
            "Cloud",
            "Code",
            "Coffee",
            "Command",
            "Compass",
            "Copy",
            "CreditCard",
            "Database",
            "Download",
            "Edit",
            "ExternalLink",
            "Eye",
            "File",
            "FileText",
            "Filter",
            "Flag",
            "Folder",
            "Globe",
            "Heart",
            "HelpCircle",
            "Home",
            "Image",
            "Info",
            "Key",
            "Layers",
            "Link",
            "List",
            "Loader",
            "Loader2",
            "Lock",
            "LogIn",
            "LogOut",
            "Mail",
            "MapPin",
            "Menu",
            "MessageCircle",
            "MessageSquare",
            "Mic",
            "Minus",
            "Music",
            "MoreHorizontal",
            "MoreVertical",
            "Moon",
            "Phone",
            "Play",
            "Plus",
            "Search",
            "Send",
            "Settings",
            "Share",
            "Share2",
            "Shield",
            "ShieldCheck",
            "ShoppingBag",
            "ShoppingCart",
            "Star",
            "Sun",
            "Tag",
            "Trash",
            "TrendingDown",
            "TrendingUp",
            "Truck",
            "Upload",
            "User",
            "Users",
            "Utensils",
            "Video",
            "Wifi",
            "X",
            "Zap"
    );

    private static final Set<String> FORBIDDEN_SOCIAL_ICONS = Set.of(
            "Instagram",
            "Facebook",
            "Twitter",
            "Github",
            "GitHub",
            "Linkedin",
            "LinkedIn",
            "Youtube",
            "YouTube",
            "TikTok",
            "Tiktok"
    );

    /*
     * =========================================================
     * LUCIDE FALLBACKS
     * =========================================================
     *
     * Gemini occasionally invents icon names or asks for social
     * brand icons that are not part of lucide-react. Those are
     * normalized to generic, known-safe icons before validation.
     */
    private static final Map<String, String> LUCIDE_FALLBACKS = Map.ofEntries(
            Map.entry("Quote", "MessageCircle"),
            Map.entry("QuoteIcon", "MessageCircle"),
            Map.entry("Instagram", "Camera"),
            Map.entry("Facebook", "Globe"),
            Map.entry("Twitter", "Globe"),
            Map.entry("Github", "Code"),
            Map.entry("GitHub", "Code"),
            Map.entry("Linkedin", "Briefcase"),
            Map.entry("LinkedIn", "Briefcase"),
            Map.entry("Youtube", "Play"),
            Map.entry("YouTube", "Play"),
            Map.entry("TikTok", "MessageCircle"),
            Map.entry("Tiktok", "MessageCircle"),
            Map.entry("Threads", "MessageCircle"),
            Map.entry("Discord", "MessageCircle"),
            Map.entry("Reddit", "MessageCircle"),
            Map.entry("WhatsApp", "MessageCircle"),
            Map.entry("XTwitter", "MessageCircle"),
            Map.entry("CircleCheck", "CheckCircle"),
            Map.entry("CircleAlert", "AlertCircle"),
            Map.entry("CircleHelp", "HelpCircle")
    );

    private static final String DEFAULT_LUCIDE_FALLBACK = "MessageCircle";

    private final ProjectRepository projectRepository;
    private final ResearchRepository researchRepository;
    private final WebsiteBlueprintRepository blueprintRepository;
    private final WebsiteSpecificationRepository specificationRepository;
    private final GeneratedWebsiteRepository generatedWebsiteRepository;
    private final GeminiService geminiService;
    private final ObjectMapper objectMapper;

    public GeneratedWebsiteService(
            ProjectRepository projectRepository,
            ResearchRepository researchRepository,
            WebsiteBlueprintRepository blueprintRepository,
            WebsiteSpecificationRepository specificationRepository,
            GeneratedWebsiteRepository generatedWebsiteRepository,
            GeminiService geminiService,
            ObjectMapper objectMapper
    ) {
        this.projectRepository = projectRepository;
        this.researchRepository = researchRepository;
        this.blueprintRepository = blueprintRepository;
        this.specificationRepository = specificationRepository;
        this.generatedWebsiteRepository = generatedWebsiteRepository;
        this.geminiService = geminiService;
        this.objectMapper = objectMapper;
    }

    /*
     * =========================================================
     * GENERATE WEBSITE
     * =========================================================
     */
    @Transactional
    public GeneratedWebsiteResponse generateWebsite(Long projectId) {

        Project project =
                projectRepository.findById(projectId)
                        .orElseThrow(() ->
                                new ProjectNotFoundException(projectId));

        Research research =
                researchRepository
                        .findByProjectId(projectId)
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Research must be completed before website generation."
                                ));

        if (research.getStatus()
                != com.webforge.model.ResearchStatus.COMPLETED) {

            throw new IllegalStateException(
                    "Research is not completed for project "
                            + projectId
            );
        }

        WebsiteBlueprint blueprint =
                blueprintRepository
                        .findByProjectId(projectId)
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Website blueprint must be generated before website generation."
                                ));

        WebsiteSpecification specification =
                specificationRepository
                        .findByProjectId(projectId)
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Website specification must be generated before website generation."
                                ));

        GeneratedWebsite generatedWebsite =
                generatedWebsiteRepository
                        .findByProjectId(projectId)
                        .orElseGet(GeneratedWebsite::new);

        generatedWebsite.setProject(project);

        generatedWebsite.setStatus(
                GeneratedWebsiteStatus.GENERATING
        );

        generatedWebsite.setErrorMessage(null);

        generatedWebsiteRepository.save(
                generatedWebsite
        );

        try {

            logger.info(
                    "============================================"
            );

            logger.info(
                    "[WEBSITE] Starting website generation for project {}",
                    projectId
            );

            String prompt =
                    buildGenerationPrompt(
                            project,
                            research,
                            blueprint,
                            specification
                    );

            logger.info(
                    "[WEBSITE] Generation prompt prepared. Length: {} characters",
                    prompt.length()
            );

            logger.info(
                    "[WEBSITE] Sending website generation request to Gemini..."
            );

            String aiResponse =
                    geminiService.generate(prompt);

            logger.info(
                    "[WEBSITE] Gemini response received. Length: {} characters",
                    aiResponse == null ? 0 : aiResponse.length()
            );

            saveGeneratedWebsite(
                    generatedWebsite,
                    aiResponse
            );

            generatedWebsite.setStatus(
                    GeneratedWebsiteStatus.COMPLETED
            );

            GeneratedWebsite saved =
                    generatedWebsiteRepository.save(
                            generatedWebsite
                    );

            logger.info(
                    "[WEBSITE] Website generation completed successfully for project {}",
                    projectId
            );

            return toResponse(
                    saved,
                    projectId
            );

        } catch (Exception exception) {

            logger.error(
                    "[WEBSITE] Website generation failed for project {}",
                    projectId,
                    exception
            );

            generatedWebsite.setStatus(
                    GeneratedWebsiteStatus.FAILED
            );

            generatedWebsite.setErrorMessage(
                    exception.getMessage()
            );

            generatedWebsiteRepository.save(
                    generatedWebsite
            );

            throw new IllegalStateException(
                    "Website generation failed: "
                            + exception.getMessage(),
                    exception
            );
        }
    }

    /*
     * =========================================================
     * GET GENERATED WEBSITE
     * =========================================================
     */
    @Transactional(readOnly = true)
    public GeneratedWebsiteResponse getGeneratedWebsite(
            Long projectId
    ) {

        GeneratedWebsite generatedWebsite =
                generatedWebsiteRepository
                        .findByProjectId(projectId)
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Website has not been generated for project "
                                                + projectId
                                ));

        return toResponse(
                generatedWebsite,
                projectId
        );
    }

    /*
     * =========================================================
     * GENERATION PROMPT
     * =========================================================
     */
    private String buildGenerationPrompt(
            Project project,
            Research research,
            WebsiteBlueprint blueprint,
            WebsiteSpecification specification
    ) {

        return """
                You are the production website code generator
                for WebForge AI.

                Your job is to generate an ORIGINAL, COMPLETE,
                PRODUCTION-QUALITY React + TypeScript website
                based strictly on the provided project,
                research, blueprint and website specification.

                =====================================================
                CORE OBJECTIVE
                =====================================================

                Generate a website that can actually be installed
                and built successfully.

                The final generated project MUST pass:

                    npm install

                followed by:

                    npm run build

                with ZERO TypeScript errors and ZERO Vite
                compilation errors.

                Do not generate a mock code listing.

                Generate a complete runnable website.

                =====================================================
                FRAMEWORK
                =====================================================

                1. Use React with TypeScript.

                2. Use a Vite-compatible project structure.

                3. Use normal React components.

                4. Use semantic HTML.

                5. Use standard CSS.

                6. Do NOT use Tailwind CSS.

                7. Do NOT use utility-first CSS frameworks.

                8. Do NOT add Tailwind configuration files.

                9. Do NOT add PostCSS or Autoprefixer merely for styling.

                10. Do not require a paid service.

                11. Do not require an external backend service.

                12. Use realistic local demo data when a real backend
                    is unavailable.

                =====================================================
                VITE PREVIEW REQUIREMENTS
                =====================================================

                The generated website will be served by WebForge AI
                under a nested URL such as:

                    /api/projects/{projectId}/preview/

                Therefore Vite MUST use a relative base.

                vite.config.ts MUST contain:

                    import { defineConfig } from 'vite';
                    import react from '@vitejs/plugin-react';

                    export default defineConfig({
                      plugins: [react()],
                      base: './',
                    });

                Never use:

                    base: '/'

                Never use an absolute production asset path.

                Do not hardcode:

                    /assets/...

                Vite must generate relative production asset
                references.

                =====================================================
                DEPENDENCY RULES
                =====================================================

                package.json is extremely important.

                EVERY external npm package imported anywhere
                in src/ MUST appear in package.json.

                NEVER import an npm package that is not listed
                in package.json.

                NEVER add a dependency that is not actually required.

                At minimum, a React website will normally require:

                    react
                    react-dom

                and the Vite development dependencies:

                    typescript
                    vite
                    @vitejs/plugin-react
                    @types/react
                    @types/react-dom

                =====================================================
                LUCIDE-REACT RULES
                =====================================================

                lucide-react MAY be used for icons.

                BUT:

                1. If ANY file imports lucide-react, package.json
                   MUST contain lucide-react.

                2. Only use valid lucide-react icon exports.

                3. NEVER invent icon names.

                4. Do NOT assume social media brands are exported
                   by lucide-react.

                NEVER use these as lucide-react imports:

                    Quote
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
                    Discord
                    Reddit

                For quotations/testimonials use MessageCircle.

                For social media links use generic valid icons
                such as:

                    Globe
                    Mail
                    ExternalLink
                    MessageCircle
                    Share2
                    Link

                or use accessible text links.

                Approved generic icons include:

                    Activity, AlertCircle, AlertTriangle, ArrowDown,
                    ArrowLeft, ArrowRight, ArrowUp, Award, Bell, Book,
                    Bookmark, Briefcase, Calendar, Camera, Check,
                    CheckCircle, ChevronDown, ChevronLeft, ChevronRight,
                    ChevronUp, Clock, Cloud, Code, Coffee, Command, Compass,
                    Copy, CreditCard, Database, Download, Edit, ExternalLink,
                    Eye, File, FileText, Filter, Flag, Folder, Globe, Heart,
                    HelpCircle, Home, Image, Info, Key, Layers, Link, List,
                    Loader, Loader2, Lock, LogIn, LogOut, Mail, MapPin, Menu,
                    MessageCircle, MessageSquare, Mic, Minus, MoreHorizontal,
                    MoreVertical, Moon, Music, Phone, Play, Plus, Search, Send,
                    Settings, Share, Share2, Shield, ShieldCheck, ShoppingBag,
                    ShoppingCart, Star, Sun, Tag, Trash, TrendingDown,
                    TrendingUp, Truck, Upload, User, Users, Utensils, Video,
                    Wifi, X, Zap.

                IMPORTANT:

                Before returning the JSON, inspect EVERY import
                from lucide-react and verify that the icon name is
                a real icon.

                =====================================================
                COMPONENT CONSISTENCY
                =====================================================

                Every React component must have consistent props.

                Before returning the final JSON:

                1. Inspect every component interface.

                2. Inspect every component usage.

                3. Make sure required props are passed.

                4. Make sure no invalid props are passed.

                5. Make sure prop names match.

                6. Make sure component exports match imports.

                7. Make sure default imports are actually default
                   exports.

                8. Make sure named imports are actually named exports.

                Example:

                    interface LightboxModalProps {
                        image: GalleryImage | null;
                        isOpen: boolean;
                        onClose: () => void;
                    }

                If the component is used with:

                    imageSrc
                    imageAlt
                    caption

                then either those props must be properly defined
                or the component usage must be corrected.

                Never leave TypeScript prop mismatches.

                =====================================================
                LOCAL IMPORT RULES
                =====================================================

                Every local import must point to a file that exists.

                Examples:

                    ./components/Header
                    ../data/mockData
                    ./pages/Home

                Before returning the final JSON:

                - inspect all local imports
                - ensure each referenced file exists
                - ensure filename casing is correct
                - ensure every page exists
                - ensure every component exists
                - ensure every data file exists

                Do not create broken imports.

                =====================================================
                TYPESCRIPT RULES
                =====================================================

                The project must compile with strict TypeScript.

                Fix:

                - missing variables
                - invalid props
                - invalid JSX
                - invalid imports
                - missing types
                - invalid function arguments
                - invalid return values
                - incorrect interfaces
                - incorrect component exports

                Do NOT disable strict mode to hide errors.

                Do NOT use:

                    // @ts-ignore

                as a shortcut.

                =====================================================
                CSS RULES
                =====================================================

                USE STANDARD CSS ONLY.

                Do NOT use:

                    Tailwind
                    Bootstrap
                    utility-first CSS frameworks

                src/main.tsx MUST import:

                    ./index.css

                src/index.css must contain the main design system.

                Include:

                - CSS variables
                - reset
                - typography
                - layout
                - buttons
                - cards
                - forms
                - navigation
                - footer
                - responsive behavior
                - hover states
                - focus states
                - mobile layouts

                The website must be responsive for:

                - mobile
                - tablet
                - desktop

                =====================================================
                FUNCTIONALITY
                =====================================================

                Navigation must work.

                Buttons should have meaningful prototype behavior.

                Forms should work locally in the browser.

                Search should provide useful local filtering or
                suggestions when relevant.

                Modals should open and close correctly.

                Carousels should work if required.

                Tabs should work if required.

                Dropdowns should work if required.

                Do not claim demo functionality is connected to
                a real production backend.

                =====================================================
                DESIGN QUALITY
                =====================================================

                The generated website should look like a real
                modern production website.

                Do not produce:

                - blank sections
                - generic placeholder blocks
                - excessive empty space
                - unfinished TODO sections
                - broken images
                - broken navigation
                - meaningless buttons

                Use realistic content based on the client.

                Use a strong visual hierarchy.

                Use responsive layouts.

                Use polished cards, forms, navigation and
                interactions where appropriate.

                =====================================================
                JSON RULES
                =====================================================

                Return ONLY one valid JSON object.

                Do NOT use Markdown.

                Do NOT wrap the JSON in:

                    ```json

                Do not put explanations before or after the JSON.

                Every file content MUST be a valid JSON string.

                Correctly escape:

                - double quotes
                - backslashes
                - control characters
                - newlines

                Never create invalid JSON escape sequences.

                =====================================================
                REQUIRED OUTPUT
                =====================================================

                {
                  "packageJson": {
                    "name": "",
                    "version": "1.0.0",
                    "private": true,
                    "scripts": {
                      "dev": "vite",
                      "build": "tsc && vite build",
                      "preview": "vite preview"
                    },
                    "dependencies": {},
                    "devDependencies": {}
                  },
                  "files": [
                    {
                      "path": "index.html",
                      "content": "complete file contents"
                    },
                    {
                      "path": "vite.config.ts",
                      "content": "complete file contents"
                    },
                    {
                      "path": "tsconfig.json",
                      "content": "complete file contents"
                    },
                    {
                      "path": "tsconfig.node.json",
                      "content": "complete file contents"
                    },
                    {
                      "path": "src/main.tsx",
                      "content": "complete file contents"
                    },
                    {
                      "path": "src/App.tsx",
                      "content": "complete file contents"
                    },
                    {
                      "path": "src/index.css",
                      "content": "complete file contents"
                    }
                  ],
                  "generationSummary": ""
                }

                =====================================================
                REQUIRED PROJECT STRUCTURE
                =====================================================

                Generate at minimum:

                    package.json
                    index.html
                    tsconfig.json
                    tsconfig.node.json
                    vite.config.ts
                    src/main.tsx
                    src/App.tsx
                    src/index.css

                Also create appropriate:

                    src/components/
                    src/pages/
                    src/data/

                Every local import must have a corresponding file.

                =====================================================
                FINAL SELF-CHECK
                =====================================================

                BEFORE returning the JSON, internally check:

                [ ] package.json is valid JSON

                [ ] package.json contains every imported npm package

                [ ] lucide-react is included if used

                [ ] every lucide icon actually exists

                [ ] no invalid social-media icon imports exist

                [ ] every local import points to an existing file

                [ ] no unsafe filesystem paths exist

                [ ] no .env files or private keys are generated

                [ ] no Node.js server-only APIs are used in frontend code

                [ ] no child_process, fs or net APIs exist

                [ ] no duplicate generated file paths exist

                [ ] every required package script exists

                [ ] every component prop matches its interface

                [ ] every component export matches its import

                [ ] no undefined variables exist

                [ ] no invalid JSX exists

                [ ] TypeScript strict compilation should succeed

                [ ] vite.config.ts exists

                [ ] vite.config.ts contains base: './'

                [ ] src/main.tsx imports ./index.css

                [ ] no Tailwind dependencies exist

                [ ] no Tailwind utility classes exist

                [ ] no Tailwind directives exist

                [ ] no broken routes exist

                [ ] all required pages exist

                [ ] forms work locally

                [ ] navigation works

                [ ] responsive CSS exists

                [ ] website is visually complete

                [ ] npm install should succeed

                [ ] npm run build should succeed

                =====================================================
                CLIENT PROJECT
                =====================================================

                Company:
                %s

                Website:
                %s

                Industry:
                %s

                Location:
                %s

                Description:
                %s

                Website goal:
                %s

                Target audience:
                %s

                Required pages:
                %s

                Required features:
                %s

                Design preferences:
                %s

                =====================================================
                RESEARCH
                =====================================================

                Company overview:
                %s

                Products and services:
                %s

                Target market:
                %s

                Competitors:
                %s

                Positioning:
                %s

                Design insights:
                %s

                Research summary:
                %s

                =====================================================
                BLUEPRINT
                =====================================================

                Design system:
                %s

                Site architecture:
                %s

                Page structure:
                %s

                Components:
                %s

                Responsive strategy:
                %s

                Functional requirements:
                %s

                Content strategy:
                %s

                Blueprint summary:
                %s

                =====================================================
                WEBSITE SPECIFICATION
                =====================================================

                Site config:
                %s

                Pages:
                %s

                Components:
                %s

                Routes:
                %s

                Content:
                %s

                Interactions:
                %s

                Styling:
                %s

                Specification summary:
                %s

                =====================================================
                QUALITY REQUIREMENTS
                =====================================================

                The generated website must:

                - compile with npm run build
                - contain no missing imports
                - contain no missing local files
                - contain no missing npm dependencies
                - contain no invalid Lucide icons
                - contain no component prop mismatches
                - contain no placeholder TODO components
                - contain no broken routes
                - contain responsive layouts
                - contain meaningful content
                - contain working navigation
                - contain usable buttons
                - contain usable forms
                - contain local demo data where necessary
                - avoid fake production integration claims
                - use standard CSS only
                - contain no Tailwind dependencies
                - contain no Tailwind utility classes
                - contain no Tailwind directives
                - contain no Tailwind configuration files
                - contain a Vite configuration with base: './'
                - use relative production asset paths
                - load CSS correctly
                - look visually complete in a browser

                Generate the complete website now.
                """.formatted(
                safe(project.getCompanyName()),
                safe(project.getCompanyWebsite()),
                safe(project.getIndustry()),
                safe(project.getLocation()),
                safe(project.getCompanyDescription()),
                safe(project.getWebsiteGoal()),
                safe(project.getTargetAudience()),
                project.getRequiredPages(),
                project.getRequiredFeatures(),
                safe(project.getDesignPreferences()),

                safe(research.getCompanyOverview()),
                safe(research.getProductsAndServices()),
                safe(research.getTargetMarket()),
                safe(research.getCompetitors()),
                safe(research.getPositioning()),
                safe(research.getDesignInsights()),
                safe(research.getResearchSummary()),

                safe(blueprint.getDesignSystem()),
                safe(blueprint.getSiteArchitecture()),
                safe(blueprint.getPageStructure()),
                safe(blueprint.getComponents()),
                safe(blueprint.getResponsiveStrategy()),
                safe(blueprint.getFunctionalRequirements()),
                safe(blueprint.getContentStrategy()),
                safe(blueprint.getBlueprintSummary()),

                safe(specification.getSiteConfig()),
                safe(specification.getPages()),
                safe(specification.getComponents()),
                safe(specification.getRoutes()),
                safe(specification.getContent()),
                safe(specification.getInteractions()),
                safe(specification.getStyling()),
                safe(specification.getSpecificationSummary())
        );
    }

    /*
     * =========================================================
     * SAVE GENERATED WEBSITE
     * =========================================================
     */
    private void saveGeneratedWebsite(
            GeneratedWebsite generatedWebsite,
            String aiResponse
    ) throws Exception {

        String cleaned =
                cleanJsonResponse(aiResponse);

        JsonNode json;

        try {

            logger.info(
                    "[WEBSITE] Parsing Gemini website JSON..."
            );

            json =
                    objectMapper.readTree(cleaned);

        } catch (Exception firstException) {

            logger.warn(
                    "[WEBSITE] Gemini returned malformed JSON."
            );

            logger.warn(
                    "[WEBSITE] Attempting automatic JSON repair..."
            );

            String repairedResponse =
                    repairMalformedJson(
                            cleaned,
                            firstException
                    );

            String repairedClean =
                    cleanJsonResponse(repairedResponse);

            try {

                json =
                        objectMapper.readTree(
                                repairedClean
                        );

                logger.info(
                        "[WEBSITE] Gemini JSON repair succeeded."
                );

            } catch (Exception secondException) {

                logger.error(
                        "[WEBSITE] Gemini JSON repair failed.",
                        secondException
                );

                throw new IllegalStateException(
                        "Gemini returned malformed website JSON and automatic repair failed.",
                        secondException
                );
            }
        }

        if (!json.isObject()) {

            throw new IllegalStateException(
                    "Gemini returned an invalid website generation response."
            );
        }

        JsonNode packageJson =
                json.get("packageJson");

        JsonNode files =
                json.get("files");

        JsonNode summary =
                json.get("generationSummary");

        if (packageJson == null
                || packageJson.isNull()
                || !packageJson.isObject()) {

            throw new IllegalStateException(
                    "Generated website is missing a valid packageJson."
            );
        }

        if (files == null
                || !files.isArray()
                || files.isEmpty()) {

            throw new IllegalStateException(
                    "Generated website contains no files."
            );
        }

        /*
         * =====================================================
         * PRODUCTION NORMALIZATION
         * =====================================================
         *
         * Repair deterministic AI mistakes before strict validation.
         * This keeps the generator resilient without hiding real
         * structural or security problems.
         */

        normalizeGeneratedFiles(
                packageJson,
                files
        );

        normalizeViteConfig(
                files
        );

        /*
         * =====================================================
         * STRICT VALIDATION
         * =====================================================
         */

        validatePackageJson(
                packageJson
        );

        validateDependencyConflicts(
                packageJson
        );

        validateFiles(
                files
        );

        validateSourceDependencies(
                packageJson,
                files
        );

        validateLocalImports(
                files
        );

        validateLucideImports(
                packageJson,
                files
        );

        /*
         * =====================================================
         * SAVE
         * =====================================================
         */

        generatedWebsite.setPackageJson(
                packageJson.toString()
        );

        generatedWebsite.setFiles(
                files.toString()
        );

        generatedWebsite.setGenerationSummary(
                summary == null || summary.isNull()
                        ? ""
                        : summary.asText()
        );
    }

    /*
     * =========================================================
     * NORMALIZE GENERATED FILES
     * =========================================================
     */
    private void normalizeGeneratedFiles(
            JsonNode packageJson,
            JsonNode files
    ) {

        if (!files.isArray()) {
            throw new IllegalStateException(
                    "Generated website files must be an array."
            );
        }

        boolean lucideUsed = false;

        for (JsonNode file : files) {
            if (!file.isObject()) {
                continue;
            }

            JsonNode contentNode = file.get("content");
            if (contentNode == null || !contentNode.isTextual()) {
                continue;
            }

            String source = contentNode.asText();

            if (source.contains("lucide-react")) {
                lucideUsed = true;
                ((ObjectNode) file).put(
                        "content",
                        sanitizeLucideSource(source)
                );
            }
        }

        if (lucideUsed) {
            ensureLucideDependency(packageJson);
        }
    }

    /*
     * =========================================================
     * SANITIZE LUCIDE SOURCE
     * =========================================================
     */
    private String sanitizeLucideSource(String source) {

        if (source == null || source.isBlank()) {
            return source;
        }

        Matcher matcher = LUCIDE_IMPORT_PATTERN.matcher(source);
        StringBuffer result = new StringBuffer();
        Map<String, String> jsxReplacements = new LinkedHashMap<>();

        while (matcher.find()) {

            String imports = matcher.group(1);
            String[] parts = imports.split(",");
            List<String> normalizedImports = new ArrayList<>();

            for (String part : parts) {
                String raw = part.trim();
                if (raw.isBlank()) {
                    continue;
                }

                String importedName = raw;
                String alias = null;

                if (importedName.contains(" as ")) {
                    int aliasIndex = importedName.indexOf(" as ");
                    alias = importedName.substring(aliasIndex + 4).trim();
                    importedName = importedName.substring(0, aliasIndex).trim();
                }

                boolean typeImport = importedName.startsWith("type ");
                if (typeImport) {
                    importedName = importedName.substring(5).trim();
                }

                String safeIcon = importedName;

                if (!SAFE_LUCIDE_ICONS.contains(importedName)) {
                    safeIcon = LUCIDE_FALLBACKS.getOrDefault(
                            importedName,
                            getSocialFallback(importedName)
                    );

                    logger.warn(
                            "[WEBSITE] Normalizing unsupported Lucide icon '{}' to '{}'",
                            importedName,
                            safeIcon
                    );

                    if (alias == null && !safeIcon.equals(importedName)) {
                        jsxReplacements.put(
                                importedName,
                                safeIcon
                        );
                    }
                }

                String normalized =
                        (typeImport ? "type " : "")
                                + safeIcon
                                + (alias == null ? "" : " as " + alias);

                normalizedImports.add(normalized);
            }

            String replacement =
                    "import { "
                            + String.join(", ", normalizedImports)
                            + " } from 'lucide-react'";

            matcher.appendReplacement(
                    result,
                    Matcher.quoteReplacement(replacement)
            );
        }

        matcher.appendTail(result);

        String sanitized = result.toString();

        for (Map.Entry<String, String> entry : jsxReplacements.entrySet()) {
            sanitized = replaceLucideJsxTags(
                    sanitized,
                    entry.getKey(),
                    entry.getValue()
            );
        }

        return sanitized;
    }

    private String replaceLucideJsxTags(
            String source,
            String oldIcon,
            String newIcon
    ) {

        if (source == null || oldIcon == null || newIcon == null
                || oldIcon.equals(newIcon)) {
            return source;
        }

        String openingPattern =
                "(?<![A-Za-z0-9_])<"
                        + Pattern.quote(oldIcon)
                        + "(?=[\\s>/])";

        source = source.replaceAll(
                openingPattern,
                Matcher.quoteReplacement("<" + newIcon)
        );

        source = source.replace(
                "</" + oldIcon + ">",
                "</" + newIcon + ">"
        );

        return source;
    }

    private String getSocialFallback(String icon) {

        if (icon == null || icon.isBlank()) {
            return DEFAULT_LUCIDE_FALLBACK;
        }

        String normalized = icon.toLowerCase();

        if (normalized.contains("instagram")) {
            return "Camera";
        }

        if (normalized.contains("youtube")) {
            return "Play";
        }

        if (normalized.contains("github")) {
            return "Code";
        }

        if (normalized.contains("linkedin")) {
            return "Briefcase";
        }

        if (normalized.contains("twitter")
                || normalized.contains("facebook")
                || normalized.contains("tiktok")
                || normalized.contains("discord")
                || normalized.contains("reddit")
                || normalized.contains("whatsapp")
                || normalized.contains("threads")) {
            return "Globe";
        }

        return DEFAULT_LUCIDE_FALLBACK;
    }

    private void ensureLucideDependency(JsonNode packageJson) {

        if (!(packageJson instanceof ObjectNode root)) {
            throw new IllegalStateException(
                    "packageJson must be an object."
            );
        }

        JsonNode dependencyNode = root.get("dependencies");
        ObjectNode dependencies;

        if (dependencyNode == null || !dependencyNode.isObject()) {
            dependencies = objectMapper.createObjectNode();
            root.set("dependencies", dependencies);
        } else {
            dependencies = (ObjectNode) dependencyNode;
        }

        if (!dependencies.has("lucide-react")) {
            dependencies.put("lucide-react", "^0.468.0");
            logger.info(
                    "[WEBSITE] Added missing lucide-react dependency."
            );
        }
    }

    /*
     * =========================================================
     * DEPENDENCY CONFLICT VALIDATION
     * =========================================================
     */
    private void validateDependencyConflicts(JsonNode packageJson) {

        JsonNode dependencies = packageJson.get("dependencies");
        JsonNode devDependencies = packageJson.get("devDependencies");

        if (dependencies == null || devDependencies == null
                || !dependencies.isObject()
                || !devDependencies.isObject()) {
            return;
        }

        Iterator<String> fields = dependencies.fieldNames();
        while (fields.hasNext()) {
            String dependency = fields.next();
            if (devDependencies.has(dependency)) {
                logger.warn(
                        "[WEBSITE] Dependency '{}' appears in both dependencies and devDependencies.",
                        dependency
                );
            }
        }
    }

    /*
     * =========================================================
     * LOCAL IMPORT VALIDATION
     * =========================================================
     */
    private void validateLocalImports(JsonNode files) {

        Set<String> generatedPaths = new HashSet<>();

        for (JsonNode file : files) {
            if (!file.isObject()) {
                continue;
            }

            JsonNode pathNode = file.get("path");
            if (pathNode != null && pathNode.isTextual()) {
                generatedPaths.add(normalizePath(pathNode.asText()));
            }
        }

        for (JsonNode file : files) {
            if (!file.isObject()) {
                continue;
            }

            JsonNode pathNode = file.get("path");
            JsonNode contentNode = file.get("content");

            if (pathNode == null || contentNode == null
                    || !pathNode.isTextual()
                    || !contentNode.isTextual()) {
                continue;
            }

            String currentFile = normalizePath(pathNode.asText());
            if (!isSourceFile(currentFile)) {
                continue;
            }

            Matcher matcher = IMPORT_PATTERN.matcher(contentNode.asText());
            while (matcher.find()) {
                String importedModule = matcher.group(1);

                if (importedModule == null
                        || !importedModule.startsWith(".")) {
                    continue;
                }

                if (!localImportExists(
                        currentFile,
                        importedModule,
                        generatedPaths
                )) {
                    throw new IllegalStateException(
                            "Broken local import '"
                                    + importedModule
                                    + "' in "
                                    + currentFile
                    );
                }
            }
        }
    }

    private boolean localImportExists(
            String currentFile,
            String importedModule,
            Set<String> generatedPaths
    ) {

        String currentDirectory =
                currentFile.contains("/")
                        ? currentFile.substring(
                                0,
                                currentFile.lastIndexOf("/")
                        )
                        : "";

        String resolved = normalizePath(
                currentDirectory + "/" + importedModule
        );

        if (generatedPaths.contains(resolved)) {
            return true;
        }

        String[] extensions = {
                ".ts", ".tsx", ".js", ".jsx", ".mjs", ".css"
        };

        for (String extension : extensions) {
            if (generatedPaths.contains(resolved + extension)) {
                return true;
            }
        }

        String[] indexFiles = {
                "/index.ts",
                "/index.tsx",
                "/index.js",
                "/index.jsx",
                "/index.css"
        };

        for (String index : indexFiles) {
            if (generatedPaths.contains(resolved + index)) {
                return true;
            }
        }

        return false;
    }

    private String normalizePath(String path) {

        if (path == null) {
            return "";
        }

        String normalized = path.trim().replace("\\", "/");

        while (normalized.contains("//")) {
            normalized = normalized.replace("//", "/");
        }

        while (normalized.startsWith("./")) {
            normalized = normalized.substring(2);
        }

        List<String> parts = new ArrayList<>();

        for (String part : normalized.split("/")) {
            if (part.isBlank() || ".".equals(part)) {
                continue;
            }

            if ("..".equals(part)) {
                if (!parts.isEmpty()) {
                    parts.remove(parts.size() - 1);
                }
                continue;
            }

            parts.add(part);
        }

        return String.join("/", parts);
    }

    /*
     * =========================================================
     * UNSAFE PATH / SOURCE VALIDATION
     * =========================================================
     */
    private boolean containsUnsafeTraversal(String path) {

        String normalized = path.replace("\\", "/");

        return normalized.equals("..")
                || normalized.startsWith("../")
                || normalized.contains("/../")
                || normalized.endsWith("/..");
    }

    private boolean isForbiddenGeneratedFile(String path) {

        String lower = path.toLowerCase();

        return lower.equals(".env")
                || lower.equals(".env.local")
                || lower.equals(".env.production")
                || lower.equals(".npmrc")
                || lower.equals(".gitconfig")
                || lower.startsWith(".git/")
                || lower.endsWith(".pem")
                || lower.endsWith(".key")
                || lower.endsWith(".p12")
                || lower.endsWith(".pfx")
                || lower.endsWith(".crt")
                || lower.endsWith(".cer");
    }

    private void validateGeneratedSourceSafety(
            String filePath,
            String source
    ) {

        if (source == null) {
            return;
        }

        String lower = source.toLowerCase();

        String[] dangerousPatterns = {
                "child_process",
                "process.exec(",
                "execsync(",
                "spawn(",
                "spawnsync(",
                "require('fs')",
                "require(\"fs\")",
                "from 'fs'",
                "from \"fs\"",
                "require('net')",
                "require(\"net\")",
                "from 'net'",
                "from \"net\""
        };

        for (String pattern : dangerousPatterns) {
            if (lower.contains(pattern.toLowerCase())) {
                throw new IllegalStateException(
                        "Potentially unsafe Node/server-side API detected in frontend file: "
                                + filePath
                                + " -> "
                                + pattern
                );
            }
        }
    }

    /*
     * =========================================================
     * PACKAGE.JSON VALIDATION
     * =========================================================
     */
    private void validatePackageJson(
            JsonNode packageJson
    ) {

        if (!packageJson.isObject()) {

            throw new IllegalStateException(
                    "packageJson must be a JSON object."
            );
        }

        JsonNode nameNode = packageJson.get("name");
        if (nameNode == null || !nameNode.isTextual()
                || nameNode.asText().isBlank()) {
            throw new IllegalStateException(
                    "Generated package.json is missing a valid package name."
            );
        }

        JsonNode versionNode = packageJson.get("version");
        if (versionNode == null || !versionNode.isTextual()
                || versionNode.asText().isBlank()) {
            throw new IllegalStateException(
                    "Generated package.json is missing a valid version."
            );
        }

        JsonNode scripts =
                packageJson.get("scripts");

        if (scripts == null
                || !scripts.isObject()) {

            throw new IllegalStateException(
                    "Generated package.json is missing scripts."
            );
        }

        JsonNode build =
                scripts.get("build");

        if (build == null
                || build.asText().isBlank()) {

            throw new IllegalStateException(
                    "Generated package.json is missing the build script."
            );
        }

        String[] requiredScripts = {
                "dev",
                "build",
                "preview"
        };

        for (String scriptName : requiredScripts) {
            JsonNode scriptNode = scripts.get(scriptName);
            if (scriptNode == null
                    || !scriptNode.isTextual()
                    || scriptNode.asText().isBlank()) {
                throw new IllegalStateException(
                        "Generated package.json is missing required script: "
                                + scriptName
                );
            }
        }

        JsonNode dependencies =
                packageJson.get("dependencies");

        if (dependencies != null
                && !dependencies.isObject()) {

            throw new IllegalStateException(
                    "package.json dependencies must be an object."
            );
        }

        JsonNode devDependencies =
                packageJson.get("devDependencies");

        if (devDependencies != null
                && !devDependencies.isObject()) {

            throw new IllegalStateException(
                    "package.json devDependencies must be an object."
            );
        }

        /*
         * Tailwind must not be introduced.
         */
        String packageText =
                packageJson.toString()
                        .toLowerCase();

        if (packageText.contains("\"tailwindcss\"")
                || packageText.contains("\"postcss\"")
                || packageText.contains("\"autoprefixer\"")) {

            throw new IllegalStateException(
                    "Generated package.json contains prohibited CSS framework dependencies."
            );
        }
    }

    /*
     * =========================================================
     * VALIDATE FILES
     * =========================================================
     */
    private void validateFiles(
            JsonNode files
    ) {

        boolean hasViteConfig = false;
        boolean hasIndexHtml = false;
        boolean hasMainTsx = false;
        boolean hasAppTsx = false;
        boolean hasIndexCss = false;

        Set<String> paths =
                new HashSet<>();

        for (JsonNode file : files) {

            if (!file.isObject()) {

                throw new IllegalStateException(
                        "Generated file entry is invalid."
                );
            }

            JsonNode path =
                    file.get("path");

            JsonNode content =
                    file.get("content");

            if (path == null
                    || path.asText().isBlank()) {

                throw new IllegalStateException(
                        "Generated file has no path."
                );
            }

            if (content == null) {

                throw new IllegalStateException(
                        "Generated file has no content: "
                                + path.asText()
                );
            }

            String filePath =
                    path.asText()
                            .trim()
                            .replace("\\", "/");

            if (filePath.startsWith("/")
                    || filePath.startsWith("\\")
                    || filePath.contains(":")
                    || containsUnsafeTraversal(filePath)) {

                throw new IllegalStateException(
                        "Unsafe generated file path: "
                                + filePath
                );
            }

            if (isForbiddenGeneratedFile(filePath)) {
                throw new IllegalStateException(
                        "Generated website contains prohibited file: "
                                + filePath
                );
            }

            if (!paths.add(filePath)) {

                throw new IllegalStateException(
                        "Duplicate generated file path: "
                                + filePath
                );
            }

            if ("vite.config.ts".equals(filePath)
                    || "vite.config.js".equals(filePath)
                    || "vite.config.mjs".equals(filePath)) {

                hasViteConfig = true;
            }

            if ("index.html".equals(filePath)) {
                hasIndexHtml = true;
            }

            if ("src/main.tsx".equals(filePath)) {
                hasMainTsx = true;
            }

            if ("src/App.tsx".equals(filePath)) {
                hasAppTsx = true;
            }

            if ("src/index.css".equals(filePath)) {
                hasIndexCss = true;
            }

            /*
             * Reject obvious Tailwind output.
             */
            if (content.isTextual()) {

                String source =
                        content.asText();

                validateGeneratedSourceSafety(
                        filePath,
                        source
                );

                if (source.contains("@tailwind")
                        || source.contains("@apply")) {

                    throw new IllegalStateException(
                            "Generated file contains Tailwind CSS directives: "
                                    + filePath
                    );
                }
            }
        }

        if (!hasViteConfig) {

            throw new IllegalStateException(
                    "Generated website is missing a Vite configuration file."
            );
        }

        if (!hasIndexHtml) {

            throw new IllegalStateException(
                    "Generated website is missing index.html."
            );
        }

        if (!hasMainTsx) {

            throw new IllegalStateException(
                    "Generated website is missing src/main.tsx."
            );
        }

        if (!hasAppTsx) {

            throw new IllegalStateException(
                    "Generated website is missing src/App.tsx."
            );
        }

        if (!hasIndexCss) {

            throw new IllegalStateException(
                    "Generated website is missing src/index.css."
            );
        }
    }

    /*
     * =========================================================
     * VALIDATE SOURCE DEPENDENCIES
     * =========================================================
     *
     * Detect external package imports and verify that they
     * exist in package.json.
     */
    private void validateSourceDependencies(
            JsonNode packageJson,
            JsonNode files
    ) {

        Set<String> dependencies =
                new HashSet<>();

        addDependencyNames(
                dependencies,
                packageJson.get("dependencies")
        );

        addDependencyNames(
                dependencies,
                packageJson.get("devDependencies")
        );

        for (JsonNode file : files) {

            if (!file.isObject()) {
                continue;
            }

            JsonNode pathNode =
                    file.get("path");

            JsonNode contentNode =
                    file.get("content");

            if (pathNode == null
                    || contentNode == null
                    || !contentNode.isTextual()) {

                continue;
            }

            String path =
                    pathNode.asText();

            if (!isSourceFile(path)) {
                continue;
            }

            String source =
                    contentNode.asText();

            Matcher matcher =
                    IMPORT_PATTERN.matcher(source);

            while (matcher.find()) {

                String importedModule =
                        matcher.group(1);

                String rootPackage =
                        getRootPackageName(
                                importedModule
                        );

                /*
                 * Ignore relative imports.
                 */
                if (rootPackage == null) {
                    continue;
                }

                /*
                 * Built-in / special modules.
                 */
                if ("react".equals(rootPackage)
                        || "react-dom".equals(rootPackage)
                        || "react-dom/client".equals(importedModule)) {

                    if (!dependencies.contains(rootPackage)) {

                        throw new IllegalStateException(
                                "Source imports "
                                        + rootPackage
                                        + " but package.json does not contain it."
                        );
                    }

                    continue;
                }

                if (!dependencies.contains(rootPackage)) {

                    throw new IllegalStateException(
                            "Generated source imports npm package '"
                                    + rootPackage
                                    + "' but package.json does not contain it."
                                    + " File: "
                                    + path
                    );
                }
            }
        }
    }

    /*
     * =========================================================
     * LUCIDE IMPORT VALIDATION
     * =========================================================
     */
    private void validateLucideImports(
            JsonNode packageJson,
            JsonNode files
    ) {

        boolean lucideUsed = false;

        for (JsonNode file : files) {
            if (!file.isObject()) {
                continue;
            }

            JsonNode content = file.get("content");
            if (content == null || !content.isTextual()) {
                continue;
            }

            String source = content.asText();
            if (!source.contains("lucide-react")) {
                continue;
            }

            lucideUsed = true;

            Matcher matcher = LUCIDE_IMPORT_PATTERN.matcher(source);
            while (matcher.find()) {

                String imports = matcher.group(1);
                String[] importedIcons = imports.split(",");

                for (String rawIcon : importedIcons) {

                    String icon = rawIcon.trim();
                    if (icon.isBlank()) {
                        continue;
                    }

                    if (icon.contains(" as ")) {
                        icon = icon.substring(0, icon.indexOf(" as ")).trim();
                    }

                    icon = icon.replace("type ", "").trim();

                    if (FORBIDDEN_SOCIAL_ICONS.contains(icon)) {
                        throw new IllegalStateException(
                                "Lucide social icon remained after normalization: "
                                        + icon
                        );
                    }

                    if (!SAFE_LUCIDE_ICONS.contains(icon)) {
                        throw new IllegalStateException(
                                "Unsupported lucide-react icon '"
                                        + icon
                                        + "' remained after normalization."
                        );
                    }
                }
            }
        }

        if (lucideUsed) {

            JsonNode dependencies = packageJson.get("dependencies");

            boolean installed =
                    dependencies != null
                            && dependencies.isObject()
                            && dependencies.has("lucide-react");

            if (!installed) {
                throw new IllegalStateException(
                        "Generated source imports lucide-react "
                                + "but package.json does not contain lucide-react."
                );
            }
        }
    }

    /*
     * =========================================================
     * ADD DEPENDENCY NAMES
     * =========================================================
     */
    private void addDependencyNames(
            Set<String> target,
            JsonNode dependencyNode
    ) {

        if (dependencyNode == null
                || !dependencyNode.isObject()) {

            return;
        }

        Iterator<String> names =
                dependencyNode.fieldNames();

        while (names.hasNext()) {

            target.add(
                    names.next()
            );
        }
    }

    /*
     * =========================================================
     * SOURCE FILE CHECK
     * =========================================================
     */
    private boolean isSourceFile(
            String path
    ) {

        String lower =
                path.toLowerCase();

        return lower.endsWith(".ts")
                || lower.endsWith(".tsx")
                || lower.endsWith(".js")
                || lower.endsWith(".jsx")
                || lower.endsWith(".mjs");
    }

    /*
     * =========================================================
     * IMPORT PATTERN
     * =========================================================
     */
    private static final Pattern IMPORT_PATTERN =
            Pattern.compile(
                    "(?:import\\s+(?:[^'\";]+?)\\s+from\\s+|import\\s*\\(\\s*|import\\s+)"
                            + "[\"']([^\"']+)[\"']"
            );

    /*
     * =========================================================
     * LUCIDE IMPORT PATTERN
     * =========================================================
     */
    private static final Pattern LUCIDE_IMPORT_PATTERN =
            Pattern.compile(
                    "import\\s*\\{([^}]+)}\\s*from\\s*[\"']lucide-react[\"']"
            );

    /*
     * =========================================================
     * ROOT PACKAGE NAME
     * =========================================================
     */
    private String getRootPackageName(
            String module
    ) {

        if (module == null
                || module.isBlank()
                || module.startsWith(".")
                || module.startsWith("/")) {

            return null;
        }

        if (module.startsWith("@")) {

            String[] parts =
                    module.split("/");

            if (parts.length >= 2) {

                return parts[0]
                        + "/"
                        + parts[1];
            }

            return module;
        }

        int slash =
                module.indexOf('/');

        if (slash < 0) {
            return module;
        }

        return module.substring(
                0,
                slash
        );
    }

    /*
     * =========================================================
     * REPAIR MALFORMED JSON
     * =========================================================
     */
    private String repairMalformedJson(
            String malformedJson,
            Exception originalException
    ) {

        String errorMessage =
                originalException.getMessage() == null
                        ? "Unknown JSON parsing error"
                        : originalException.getMessage();

        String repairPrompt = """
                You are a JSON repair engine for WebForge AI.

                The text below was generated by an AI website
                generator.

                It was supposed to be ONE valid JSON object but
                contains invalid JSON syntax.

                Repair ONLY the JSON syntax.

                IMPORTANT:

                1. Return ONLY the corrected JSON object.

                2. Do not use Markdown.

                3. Do not use a Markdown code block.

                4. Do not change the meaning of the website.

                5. Do not remove files.

                6. Do not remove source code.

                7. Preserve all file paths.

                8. Preserve all source-code content.

                9. Properly escape double quotes inside JSON strings.

                10. Properly escape backslashes inside JSON strings.

                11. Never create invalid JSON escape sequences.

                12. Use correctly escaped JSON newlines inside strings.

                13. Make sure the final result can be parsed by
                    Jackson ObjectMapper.readTree().

                JSON parser error:

                %s

                MALFORMED JSON:

                %s
                """.formatted(
                errorMessage,
                malformedJson
        );

        logger.info(
                "[WEBSITE] Sending malformed JSON to Gemini repair engine..."
        );

        String repaired =
                geminiService.generate(
                        repairPrompt
                );

        if (repaired == null
                || repaired.isBlank()) {

            throw new IllegalStateException(
                    "Gemini JSON repair returned an empty response."
            );
        }

        return repaired;
    }

    /*
     * =========================================================
     * VITE NORMALIZATION
     * =========================================================
     *
     * This is intentionally preserved because your preview
     * endpoint serves generated websites from a nested path.
     */
    private void normalizeViteConfig(
            JsonNode files
    ) {

        if (!files.isArray()) {

            throw new IllegalStateException(
                    "Generated website files must be an array."
            );
        }

        JsonNode viteFile = null;

        for (JsonNode file : files) {

            if (!file.isObject()) {
                continue;
            }

            JsonNode pathNode =
                    file.get("path");

            if (pathNode == null) {
                continue;
            }

            String path =
                    pathNode.asText()
                            .trim();

            if ("vite.config.ts".equals(path)
                    || "vite.config.js".equals(path)
                    || "vite.config.mjs".equals(path)) {

                viteFile = file;
                break;
            }
        }

        if (viteFile == null) {

            throw new IllegalStateException(
                    "Generated website is missing vite.config.ts."
            );
        }

        String viteConfig = """
                import { defineConfig } from 'vite';
                import react from '@vitejs/plugin-react';

                export default defineConfig({
                  plugins: [react()],
                  base: './',
                });
                """;

        if (!viteFile.isObject()) {

            throw new IllegalStateException(
                    "Vite configuration file is invalid."
            );
        }

        ((ObjectNode) viteFile)
                .put(
                        "content",
                        viteConfig
                );

        logger.info(
                "[WEBSITE] Normalized Vite configuration with base: './'."
        );
    }

    /*
     * =========================================================
     * RESPONSE
     * =========================================================
     */
    private GeneratedWebsiteResponse toResponse(
            GeneratedWebsite generatedWebsite,
            Long projectId
    ) {

        return new GeneratedWebsiteResponse(
                generatedWebsite.getId(),
                projectId,
                generatedWebsite.getStatus(),
                generatedWebsite.getFiles(),
                generatedWebsite.getPackageJson(),
                generatedWebsite.getGenerationSummary(),
                generatedWebsite.getErrorMessage(),
                generatedWebsite.getCreatedAt(),
                generatedWebsite.getUpdatedAt()
        );
    }

    /*
     * =========================================================
     * CLEAN GEMINI RESPONSE
     * =========================================================
     */
    private String cleanJsonResponse(
            String response
    ) {

        if (response == null || response.isBlank()) {
            throw new IllegalStateException(
                    "Gemini returned an empty website."
            );
        }

        String cleaned = response.trim();

        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7);
        } else if (cleaned.startsWith("```JSON")) {
            cleaned = cleaned.substring(7);
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3);
        }

        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length() - 3);
        }

        cleaned = cleaned.trim();

        int firstBrace = cleaned.indexOf("{");
        int lastBrace = cleaned.lastIndexOf("}");

        if (firstBrace >= 0 && lastBrace > firstBrace) {
            String candidate = cleaned.substring(firstBrace, lastBrace + 1);
            if (candidate.contains("\"files\"")) {
                cleaned = candidate;
            }
        }

        return cleaned.trim();
    }

    /*
     * =========================================================
     * SAFE STRING
     * =========================================================
     */
    private String safe(
            String value
    ) {

        return value == null
                || value.isBlank()
                ? "Not provided"
                : value;
    }
}