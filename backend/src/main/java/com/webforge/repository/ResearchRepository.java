package com.webforge.repository;

import com.webforge.model.Research;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ResearchRepository extends JpaRepository<Research, Long> {

    Optional<Research> findByProjectId(Long projectId);
}