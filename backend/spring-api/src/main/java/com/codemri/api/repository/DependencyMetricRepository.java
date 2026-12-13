package com.codemri.api.repository;

import com.codemri.api.entity.DependencyMetricEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DependencyMetricRepository extends JpaRepository<DependencyMetricEntity, UUID> {

    List<DependencyMetricEntity> findByAnalysisRunIdOrderByStructuralCentralityDescFilePathAsc(UUID analysisRunId);

    Optional<DependencyMetricEntity> findByAnalysisRunIdAndSourceFileId(UUID analysisRunId, UUID sourceFileId);
}
