package com.webforge.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "projects")
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String companyName;

    @Column(length = 500)
    private String companyWebsite;

    @Column(nullable = false, length = 255)
    private String industry;

    @Column(nullable = false, length = 255)
    private String location;

    @Column(columnDefinition = "TEXT")
    private String companyDescription;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String websiteGoal;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String targetAudience;

    @ElementCollection
    @CollectionTable(name = "project_required_pages", joinColumns = @JoinColumn(name = "project_id"))
    @Column(name = "page_name", nullable = false, length = 255)
    private List<String> requiredPages = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "project_required_features", joinColumns = @JoinColumn(name = "project_id"))
    @Column(name = "feature_name", nullable = false, length = 255)
    private List<String> requiredFeatures = new ArrayList<>();

    @Column(columnDefinition = "TEXT")
    private String designPreferences;

    @ElementCollection
    @CollectionTable(name = "project_reference_websites", joinColumns = @JoinColumn(name = "project_id"))
    @Column(name = "website_url", nullable = false, length = 500)
    private List<String> referenceWebsites = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "project_competitor_websites", joinColumns = @JoinColumn(name = "project_id"))
    @Column(name = "website_url", nullable = false, length = 500)
    private List<String> competitorWebsites = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ProjectStatus status = ProjectStatus.DRAFT;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getCompanyWebsite() { return companyWebsite; }
    public void setCompanyWebsite(String companyWebsite) { this.companyWebsite = companyWebsite; }
    public String getIndustry() { return industry; }
    public void setIndustry(String industry) { this.industry = industry; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getCompanyDescription() { return companyDescription; }
    public void setCompanyDescription(String companyDescription) { this.companyDescription = companyDescription; }
    public String getWebsiteGoal() { return websiteGoal; }
    public void setWebsiteGoal(String websiteGoal) { this.websiteGoal = websiteGoal; }
    public String getTargetAudience() { return targetAudience; }
    public void setTargetAudience(String targetAudience) { this.targetAudience = targetAudience; }
    public List<String> getRequiredPages() { return requiredPages; }
    public void setRequiredPages(List<String> requiredPages) { this.requiredPages = new ArrayList<>(requiredPages); }
    public List<String> getRequiredFeatures() { return requiredFeatures; }
    public void setRequiredFeatures(List<String> requiredFeatures) { this.requiredFeatures = new ArrayList<>(requiredFeatures); }
    public String getDesignPreferences() { return designPreferences; }
    public void setDesignPreferences(String designPreferences) { this.designPreferences = designPreferences; }
    public List<String> getReferenceWebsites() { return referenceWebsites; }
    public void setReferenceWebsites(List<String> referenceWebsites) { this.referenceWebsites = new ArrayList<>(referenceWebsites); }
    public List<String> getCompetitorWebsites() { return competitorWebsites; }
    public void setCompetitorWebsites(List<String> competitorWebsites) { this.competitorWebsites = new ArrayList<>(competitorWebsites); }
    public ProjectStatus getStatus() { return status; }
    public void setStatus(ProjectStatus status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
