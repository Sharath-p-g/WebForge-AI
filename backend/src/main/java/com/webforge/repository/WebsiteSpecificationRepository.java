package com.webforge.repository;

import com.webforge.model.WebsiteSpecification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WebsiteSpecificationRepository
        extends JpaRepository<WebsiteSpecification, Long> {

    Optional<WebsiteSpecification> findByProjectId(Long projectId);
}