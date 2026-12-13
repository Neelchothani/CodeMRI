package com.codemri.api.repository;

import com.codemri.api.entity.RepositoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RepositoryEntityRepository extends JpaRepository<RepositoryEntity, UUID> {

    Optional<RepositoryEntity> findByRepositoryUrlIgnoreCase(String repositoryUrl);

    List<RepositoryEntity> findAllByOrderByCreatedAtDesc();
}
