package com.codemri.api.repository;

import com.codemri.api.entity.ComponentFileMappingEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ComponentFileMappingRepository extends JpaRepository<ComponentFileMappingEntity, UUID> {

    List<ComponentFileMappingEntity> findByAnalysisRunIdOrderByFilePathAsc(UUID analysisRunId);

    List<ComponentFileMappingEntity> findByComponentIdOrderByFilePathAsc(UUID componentId);
}
