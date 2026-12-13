package com.codemri.api.repository;

import com.codemri.api.entity.AnalysisRunEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AnalysisRunRepository extends JpaRepository<AnalysisRunEntity, UUID> {

    Optional<AnalysisRunEntity> findTopByRepositoryIdOrderByStartedAtDesc(UUID repositoryId);
}
