package com.codemri.api.repository;

import com.codemri.api.entity.CodeElementEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CodeElementRepository extends JpaRepository<CodeElementEntity, UUID> {

    List<CodeElementEntity> findBySourceFileIdOrderByStartLineAsc(UUID sourceFileId);
}
