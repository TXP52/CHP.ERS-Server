package com.chp.chpers.repository;

import com.chp.chpers.entity.CertificateEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface CertificateRepository extends JpaRepository<CertificateEntity, Integer>, JpaSpecificationExecutor<CertificateEntity> {

    // <<< THAY ĐỔI: Join với standard thay vì template
    @Query("SELECT c FROM CertificateEntity c LEFT JOIN FETCH c.standard WHERE c.user.id = :userId AND c.isDeleted = false")
    Page<CertificateEntity> findByUser_IdAndIsDeletedFalse(@Param("userId") Integer userId, Pageable pageable);

    // <<< THAY ĐỔI: Join với standard thay vì template
    @Query("SELECT c FROM CertificateEntity c " +
            "LEFT JOIN FETCH c.user u " +
            "LEFT JOIN FETCH c.standard s " + // s for standard
            "LEFT JOIN FETCH c.tags " +
            "WHERE c.id = :id AND c.isDeleted = false")
    Optional<CertificateEntity> findByIdAndIsDeletedFalse(@Param("id") Integer id);

    // Query này không thay đổi vì nó join qua bảng trung gian
    @Query("SELECT ucvs.userCertificate FROM UserCertificateValidatesUserSkill ucvs " +
            "WHERE ucvs.userSkill.id = :userSkillId AND ucvs.userCertificate.isDeleted = false")
    Page<CertificateEntity> findByUserSkillIdViaValidationLink(@Param("userSkillId") Integer userSkillId, Pageable pageable);

    // Query này không thay đổi
    @Query("SELECT DISTINCT c FROM CertificateEntity c JOIN FETCH c.tags t " +
            "WHERE c.user.id = :userId AND t.name = :tagName AND c.isDeleted = false")
    Page<CertificateEntity> findByUser_IdAndTagNameAndIsDeletedFalse(@Param("userId") Integer userId, @Param("tagName") String tagName, Pageable pageable);

    @Query("SELECT DISTINCT c.major FROM CertificateEntity c WHERE c.major IS NOT NULL AND c.major <> '' ORDER BY c.major")
    List<String> findDistinctMajors();

    @Query("SELECT DISTINCT c.rank FROM CertificateEntity c WHERE c.rank IS NOT NULL AND c.rank <> '' ORDER BY c.rank")
    List<String> findDistinctRanks();

    @Query("SELECT c FROM CertificateEntity c WHERE c.isDeleted = false AND c.expiryDate BETWEEN :startDate AND :endDate")
    List<CertificateEntity> findCertificatesExpiringBetween(LocalDate startDate, LocalDate endDate);

    boolean existsByStandard_IdAndIsDeletedFalse(Integer standardId);

}