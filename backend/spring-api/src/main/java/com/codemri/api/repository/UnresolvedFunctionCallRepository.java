package com.codemri.api.repository;

import com.codemri.api.entity.UnresolvedFunctionCallEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface UnresolvedFunctionCallRepository extends JpaRepository<UnresolvedFunctionCallEntity, UUID> {

    List<UnresolvedFunctionCallEntity> findByAnalysisRunIdOrderByCallerFilePathAscLineNumberAsc(UUID analysisRunId);

    List<UnresolvedFunctionCallEntity> findByAnalysisRunIdAndCallerFileIdOrderByLineNumberAsc(UUID analysisRunId, UUID callerFileId);
}
