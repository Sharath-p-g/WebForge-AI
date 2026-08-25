package com.webforge.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "website_blueprints")
public class WebsiteBlueprint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "project_id", nullable = false, unique = true)
    private Project project;

    @Column(columnDefinition = "TEXT")
    private String designSystem;

    @Column(columnDefinition = "TEXT")
    private String siteArchitecture;

    @Column(columnDefinition = "TEXT")
    private String pageStructure;

    @Column(columnDefinition = "TEXT")
    private String components;

    @Column(columnDefinition = "TEXT")
    private String responsiveStrategy;

    @Column(columnDefinition = "TEXT")
    private String functionalRequirements;

    @Column(columnDefinition = "TEXT")
    private String contentStrategy;

    @Column(columnDefinition = "TEXT")
    private String blueprintSummary;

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

    public Long getId() {
        return id;
    }

    public Project getProject() {
        return project;
    }

    public void setProject(Project project) {
        this.project = project;
    }

    public String getDesignSystem() {
        return designSystem;
    }

    public void setDesignSystem(String designSystem) {
        this.designSystem = designSystem;
    }

    public String getSiteArchitecture() {
        return siteArchitecture;
    }

    public void setSiteArchitecture(String siteArchitecture) {
        this.siteArchitecture = siteArchitecture;
    }

    public String getPageStructure() {
        return pageStructure;
    }

    public void setPageStructure(String pageStructure) {
        this.pageStructure = pageStructure;
    }

    public String getComponents() {
        return components;
    }

    public void setComponents(String components) {
        this.components = components;
    }

    public String getResponsiveStrategy() {
        return responsiveStrategy;
    }

    public void setResponsiveStrategy(String responsiveStrategy) {
        this.responsiveStrategy = responsiveStrategy;
    }

    public String getFunctionalRequirements() {
        return functionalRequirements;
    }

    public void setFunctionalRequirements(String functionalRequirements) {
        this.functionalRequirements = functionalRequirements;
    }

    public String getContentStrategy() {
        return contentStrategy;
    }

    public void setContentStrategy(String contentStrategy) {
        this.contentStrategy = contentStrategy;
    }

    public String getBlueprintSummary() {
        return blueprintSummary;
    }

    public void setBlueprintSummary(String blueprintSummary) {
        this.blueprintSummary = blueprintSummary;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}