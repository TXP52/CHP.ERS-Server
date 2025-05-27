package com.chp.chpers.repository;

import com.chp.chpers.entity.AuditLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogEntityRepository extends JpaRepository<AuditLogEntity, Integer> {
}