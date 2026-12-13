package com.codemri.api.repository;

import com.codemri.api.entity.CoChangeRelationshipEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CoChangeRelationshipRepository extends JpaRepository<CoChangeRelationshipEntity, UUID> {

    List<CoChangeRelationshipEntity> findByAnalysisRunIdOrderByCoChangeCountDesc(
            UUID analysisRunId,
            Pageable pageable
    );
}
