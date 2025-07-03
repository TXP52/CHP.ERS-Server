package com.chp.chpers.repository;

import com.chp.chpers.entity.FailedApprovalEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FailedApprovalEventRepository extends JpaRepository<FailedApprovalEventEntity, Long> {
}