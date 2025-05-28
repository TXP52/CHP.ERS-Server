package com.chp.chpers.repository;

import com.chp.chpers.entity.ResourceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ResourceEntityRepository extends JpaRepository<ResourceEntity, Integer> {
    Optional<ResourceEntity> findByCode(String code);
}

