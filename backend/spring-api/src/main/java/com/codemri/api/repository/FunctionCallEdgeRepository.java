package com.codemri.api.repository;

import com.codemri.api.entity.FunctionCallEdgeEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FunctionCallEdgeRepository extends JpaRepository<FunctionCallEdgeEntity, UUID> {

    List<FunctionCallEdgeEntity> findByAnalysisRunIdOrderByCallerFilePathAscLineNumberAsc(UUID analysisRunId);

    List<FunctionCallEdgeEntity> findByAnalysisRunIdAndCallerFileIdOrderByLineNumberAsc(UUID analysisRunId, UUID callerFileId);

    List<FunctionCallEdgeEntity> findByAnalysisRunIdAndCalleeFileIdOrderByCallerFilePathAscLineNumberAsc(UUID analysisRunId, UUID calleeFileId);
}
