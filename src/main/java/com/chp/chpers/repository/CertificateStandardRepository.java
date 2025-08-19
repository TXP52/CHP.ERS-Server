package com.chp.chpers.repository;

import com.chp.chpers.entity.CertificateStandardEntity; // <<< THAY ĐỔI
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
// <<< THAY ĐỔI: Đổi tên Repository và Entity
public interface CertificateStandardRepository extends JpaRepository<CertificateStandardEntity, Integer>, JpaSpecificationExecutor<CertificateStandardEntity> {

    Optional<CertificateStandardEntity> findByNameIgnoreCaseAndIsDeletedFalse(String name);

    Optional<CertificateStandardEntity> findByIdAndIsDeletedFalse(Integer id);

    List<CertificateStandardEntity> findByIsDeletedFalse();

    Page<CertificateStandardEntity> findByIsDeletedFalse(Pageable pageable);

    // <<< THAY ĐỔI: Query với Entity và alias mới
    @Query("SELECT cs FROM CertificateStandardEntity cs LEFT JOIN FETCH cs.validatedSkills WHERE cs.id = :id AND cs.isDeleted = false")
    Optional<CertificateStandardEntity> findByIdWithSkillsAndIsDeletedFalse(@Param("id") Integer id);

    // <<< THAY ĐỔI: Query với Entity và alias mới
    @Query("SELECT cs FROM CertificateStandardEntity cs WHERE cs.isDeleted = false AND " +
            "(LOWER(cs.name) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
            "LOWER(cs.description) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
            "LOWER(cs.issuingOrganization) LIKE LOWER(CONCAT('%', :searchTerm, '%')))")
    Page<CertificateStandardEntity> searchAndIsDeletedFalse(@Param("searchTerm") String searchTerm, Pageable pageable);

    Optional<CertificateStandardEntity> findByNameIgnoreCase(String name);

    boolean existsByValidatedSkills_IdAndIsDeletedFalse(Integer skillId);


}