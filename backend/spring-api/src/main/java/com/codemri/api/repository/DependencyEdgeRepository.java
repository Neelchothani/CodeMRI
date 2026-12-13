package com.codemri.api.repository;

import com.codemri.api.entity.DependencyEdgeEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DependencyEdgeRepository extends JpaRepository<DependencyEdgeEntity, UUID> {

    List<DependencyEdgeEntity> findByAnalysisRunIdOrderBySourceFilePathAscLineNumberAsc(UUID analysisRunId);

    List<DependencyEdgeEntity> findByAnalysisRunIdAndSourceFileIdOrderByLineNumberAsc(UUID analysisRunId, UUID sourceFileId);

    List<DependencyEdgeEntity> findByAnalysisRunIdAndTargetFileIdOrderBySourceFilePathAscLineNumberAsc(UUID analysisRunId, UUID targetFileId);
}
