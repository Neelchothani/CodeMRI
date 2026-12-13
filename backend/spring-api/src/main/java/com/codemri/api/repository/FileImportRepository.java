package com.codemri.api.repository;

import com.codemri.api.entity.FileImportEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FileImportRepository extends JpaRepository<FileImportEntity, UUID> {

    List<FileImportEntity> findBySourceFileIdOrderByLineNumberAsc(UUID sourceFileId);
}
