package com.webforge.repository;

import com.webforge.model.GeneratedWebsite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GeneratedWebsiteRepository
        extends JpaRepository<GeneratedWebsite, Long> {

    Optional<GeneratedWebsite> findByProjectId(Long projectId);
}