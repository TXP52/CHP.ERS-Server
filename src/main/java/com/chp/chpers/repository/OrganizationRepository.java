package com.chp.chpers.repository;

import com.chp.chpers.entity.OrganizationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrganizationRepository extends JpaRepository<OrganizationEntity, Long> {
    List<OrganizationEntity> findByType(Integer type);
    OrganizationEntity findFirstByUserId(Long userId);

} 