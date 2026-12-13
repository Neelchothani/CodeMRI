package com.codemri.api.repository;

import com.codemri.api.entity.ContributorEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ContributorRepository extends JpaRepository<ContributorEntity, UUID> {

    List<ContributorEntity> findByRepositoryIdOrderByCommitCountDesc(UUID repositoryId);
}
