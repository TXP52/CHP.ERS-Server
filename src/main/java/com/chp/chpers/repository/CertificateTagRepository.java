package com.chp.chpers.repository;

import com.chp.chpers.entity.CertificateTagEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor; // For dynamic queries if needed
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface CertificateTagRepository extends JpaRepository<CertificateTagEntity, Integer>, JpaSpecificationExecutor<CertificateTagEntity> {
    Optional<CertificateTagEntity> findByNameIgnoreCase(String name);
    List<CertificateTagEntity> findByNameInIgnoreCase(Set<String> names); // Changed to List for broader compatibility
}