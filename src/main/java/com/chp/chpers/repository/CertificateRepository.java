package com.chp.chpers.repository;

import com.chp.chpers.entity.CertificateEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CertificateRepository extends JpaRepository<CertificateEntity, Integer> {
    List<CertificateEntity> findByUserSkill_Id(Integer userSkillId);
    List<CertificateEntity> findByUserSkill_User_Id(Integer userId);
}
