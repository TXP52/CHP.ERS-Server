package com.chp.chpers.repository;

import com.chp.chpers.entity.PermissionEntity;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PermissionEntityRepository extends JpaRepository<PermissionEntity, Integer> {

    Optional<Object> findByName(@NotBlank String name);
}