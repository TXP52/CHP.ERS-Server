package com.chp.chpers.repository;

import com.chp.chpers.entity.CertificateTemplateEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;

@Repository
public interface CertificateTemplateRepository extends JpaRepository<CertificateTemplateEntity, Integer>, JpaSpecificationExecutor<CertificateTemplateEntity> {
    Optional<CertificateTemplateEntity> findByNameIgnoreCaseAndIsDeletedFalse(String name);
    Optional<CertificateTemplateEntity> findByIdAndIsDeletedFalse(Integer id);

    // Find all non-deleted templates
    List<CertificateTemplateEntity> findByIsDeletedFalse();
    Page<CertificateTemplateEntity> findByIsDeletedFalse(Pageable pageable);


    // Fetch with skills for detail view to avoid N+1
    @Query("SELECT ct FROM CertificateTemplateEntity ct LEFT JOIN FETCH ct.providedSkills WHERE ct.id = :id AND ct.isDeleted = false")
    Optional<CertificateTemplateEntity> findByIdWithSkillsAndIsDeletedFalse(@Param("id") Integer id);

    // Example for searching non-deleted templates
    @Query("SELECT ct FROM CertificateTemplateEntity ct WHERE ct.isDeleted = false AND " +
            "(LOWER(ct.name) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
            "LOWER(ct.description) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
            "LOWER(ct.issuingOrganization) LIKE LOWER(CONCAT('%', :searchTerm, '%')))")
    Page<CertificateTemplateEntity> searchAndIsDeletedFalse(@Param("searchTerm") String searchTerm, Pageable pageable);
}