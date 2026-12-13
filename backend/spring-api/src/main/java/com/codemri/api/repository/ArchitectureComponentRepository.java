package com.codemri.api.repository;

import com.codemri.api.entity.ArchitectureComponentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ArchitectureComponentRepository extends JpaRepository<ArchitectureComponentEntity, UUID> {

    List<ArchitectureComponentEntity> findByAnalysisRunIdOrderByFileCountDescComponentNameAsc(UUID analysisRunId);

    Optional<ArchitectureComponentEntity> findByIdAndRepositoryId(UUID id, UUID repositoryId);

    Optional<ArchitectureComponentEntity> findByAnalysisRunIdAndComponentName(UUID analysisRunId, String componentName);
}
