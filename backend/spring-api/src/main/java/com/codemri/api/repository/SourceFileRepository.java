package com.codemri.api.repository;

import com.codemri.api.entity.SourceFileEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SourceFileRepository extends JpaRepository<SourceFileEntity, UUID> {

    List<SourceFileEntity> findByAnalysisRunIdOrderByFilePathAsc(UUID analysisRunId);

    Optional<SourceFileEntity> findByIdAndRepositoryId(UUID id, UUID repositoryId);
}
