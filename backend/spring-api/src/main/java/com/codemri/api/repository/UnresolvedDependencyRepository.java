package com.codemri.api.repository;

import com.codemri.api.entity.UnresolvedDependencyEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface UnresolvedDependencyRepository extends JpaRepository<UnresolvedDependencyEntity, UUID> {

    List<UnresolvedDependencyEntity> findByAnalysisRunIdOrderBySourceFilePathAscLineNumberAsc(UUID analysisRunId);

    List<UnresolvedDependencyEntity> findByAnalysisRunIdAndSourceFileIdOrderByLineNumberAsc(UUID analysisRunId, UUID sourceFileId);
}
