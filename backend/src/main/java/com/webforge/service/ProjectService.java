package com.webforge.service;

import com.webforge.dto.ProjectRequest;
import com.webforge.dto.ProjectResponse;
import com.webforge.model.Project;
import com.webforge.model.ProjectStatus;
import com.webforge.repository.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;

    public ProjectService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    @Transactional
    public ProjectResponse create(ProjectRequest request) {
        Project project = new Project();
        applyRequest(project, request);
        project.setStatus(ProjectStatus.DRAFT);
        return toResponse(projectRepository.save(project));
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> getAll() {
        return projectRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProjectResponse getById(Long id) {
        return toResponse(findProject(id));
    }

    @Transactional
    public ProjectResponse update(Long id, ProjectRequest request) {
        Project project = findProject(id);
        applyRequest(project, request);
        return toResponse(projectRepository.save(project));
    }

    @Transactional
    public void delete(Long id) {
        projectRepository.delete(findProject(id));
    }

    private Project findProject(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new ProjectNotFoundException(id));
    }

    private void applyRequest(Project project, ProjectRequest request) {
        project.setCompanyName(request.companyName().trim());
        project.setCompanyWebsite(trimToNull(request.companyWebsite()));
        project.setIndustry(request.industry().trim());
        project.setLocation(request.location().trim());
        project.setCompanyDescription(trimToNull(request.companyDescription()));
        project.setWebsiteGoal(request.websiteGoal().trim());
        project.setTargetAudience(request.targetAudience().trim());
        project.setRequiredPages(normalizeValues(request.requiredPages()));
        project.setRequiredFeatures(normalizeValues(request.requiredFeatures()));
        project.setDesignPreferences(trimToNull(request.designPreferences()));
        project.setReferenceWebsites(normalizeValues(request.referenceWebsites()));
        project.setCompetitorWebsites(normalizeValues(request.competitorWebsites()));
    }

    private List<String> normalizeValues(List<String> values) {
        if (values == null) {
            return List.of();
        }
        return values.stream().map(String::trim).toList();
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private ProjectResponse toResponse(Project project) {
        return new ProjectResponse(
                project.getId(),
                project.getCompanyName(),
                project.getCompanyWebsite(),
                project.getIndustry(),
                project.getLocation(),
                project.getCompanyDescription(),
                project.getWebsiteGoal(),
                project.getTargetAudience(),
                List.copyOf(project.getRequiredPages()),
                List.copyOf(project.getRequiredFeatures()),
                project.getDesignPreferences(),
                List.copyOf(project.getReferenceWebsites()),
                List.copyOf(project.getCompetitorWebsites()),
                project.getStatus(),
                project.getCreatedAt(),
                project.getUpdatedAt()
        );
    }
}
