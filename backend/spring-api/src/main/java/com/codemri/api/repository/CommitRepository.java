package com.codemri.api.repository;

import com.codemri.api.entity.CommitEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CommitRepository extends JpaRepository<CommitEntity, UUID> {

    List<CommitEntity> findByRepositoryIdOrderByCommittedAtDesc(UUID repositoryId);

    List<CommitEntity> findByRepositoryIdOrderByCommittedAtDesc(UUID repositoryId, Pageable pageable);
}
