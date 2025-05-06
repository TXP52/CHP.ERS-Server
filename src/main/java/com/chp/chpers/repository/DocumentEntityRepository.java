package com.chp.chpers.repository;

import com.chp.chpers.entity.DocumentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentEntityRepository extends JpaRepository<DocumentEntity, Integer> {
}