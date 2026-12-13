package com.codemri.api.repository;

import com.codemri.api.entity.CommitFileEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface CommitFileRepository extends JpaRepository<CommitFileEntity, UUID> {

    List<CommitFileEntity> findByCommitIdIn(Collection<UUID> commitIds);

    @Query("""
            SELECT cf.filePath, COUNT(cf.id), COALESCE(SUM(cf.insertions), 0), COALESCE(SUM(cf.deletions), 0)
            FROM CommitFileEntity cf
            WHERE cf.repositoryId = :repositoryId
            GROUP BY cf.filePath
            ORDER BY COUNT(cf.id) DESC, cf.filePath ASC
            """)
    List<Object[]> findTopModifiedFiles(@Param("repositoryId") UUID repositoryId, Pageable pageable);
}
