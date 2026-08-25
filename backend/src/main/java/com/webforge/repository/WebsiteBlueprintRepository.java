package com.webforge.repository;

import com.webforge.model.WebsiteBlueprint;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WebsiteBlueprintRepository
        extends JpaRepository<WebsiteBlueprint, Long> {

    Optional<WebsiteBlueprint> findByProjectId(Long projectId);
}