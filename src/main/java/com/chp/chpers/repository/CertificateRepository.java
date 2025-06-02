package com.chp.chpers.repository;

import com.chp.chpers.entity.CertificateEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CertificateRepository extends JpaRepository<CertificateEntity, Integer> {
    // List theo userSkill, chỉ những isDeleted=false
    Page<CertificateEntity> findByUserSkill_IdAndIsDeletedFalse(
            Integer userSkillId, Pageable pageable);

    // List theo user (bất kể userSkill), chỉ isDeleted=false
    Page<CertificateEntity> findByUserSkill_User_IdAndIsDeletedFalse(
            Integer userId, Pageable pageable);
}
