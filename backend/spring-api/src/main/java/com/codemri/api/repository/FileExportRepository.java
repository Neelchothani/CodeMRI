package com.codemri.api.repository;

import com.codemri.api.entity.FileExportEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FileExportRepository extends JpaRepository<FileExportEntity, UUID> {

    List<FileExportEntity> findBySourceFileIdOrderByLineNumberAsc(UUID sourceFileId);
}
