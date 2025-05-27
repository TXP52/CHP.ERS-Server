package com.chp.chpers.repository;

import com.chp.chpers.entity.PermissionAuditLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PermissionAuditLogRepository extends JpaRepository<PermissionAuditLogEntity, Integer> {
}