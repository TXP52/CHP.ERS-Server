package com.chp.chpers.repository;

import com.chp.chpers.entity.CompanyEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyEntityRepository extends JpaRepository<CompanyEntity, Integer> {
}