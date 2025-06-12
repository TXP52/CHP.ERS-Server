package com.chp.chpers.repository;

import com.chp.chpers.entity.UserCertificateValidatesUserSkill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional; // Thêm
import java.util.Set;

@Repository
public interface UserCertificateValidatesUserSkillRepository extends JpaRepository<UserCertificateValidatesUserSkill, Long> {

    // Đã có trong file bạn cung cấp, đảm bảo tên khớp với lời gọi trong service
    List<UserCertificateValidatesUserSkill> findByUserCertificate_Id(Integer userCertificateId);

    List<UserCertificateValidatesUserSkill> findByUserSkill_Id(Integer userSkillId);

    Optional<UserCertificateValidatesUserSkill> findByUserCertificate_IdAndUserSkill_Id(Integer userCertificateId, Integer userSkillId);

    @Modifying
    @Query("DELETE FROM UserCertificateValidatesUserSkill ucvus WHERE ucvus.userCertificate.id = :userCertificateId")
    void deleteByUserCertificateId(@Param("userCertificateId") Integer userCertificateId);

    @Modifying
    @Query("DELETE FROM UserCertificateValidatesUserSkill ucvus WHERE ucvus.userSkill.id = :userSkillId")
    void deleteByUserSkillId(@Param("userSkillId") Integer userSkillId);

    @Modifying
    @Query("DELETE FROM UserCertificateValidatesUserSkill ucvus WHERE ucvus.userSkill.id IN :userSkillIds")
    void deleteByUserSkill_IdIn(@Param("userSkillIds") Set<Integer> userSkillIds);

    @Modifying
    @Query("DELETE FROM UserCertificateValidatesUserSkill ucvus WHERE ucvus.userCertificate.id IN :certificateIds")
    void deleteByUserCertificate_IdIn(@Param("certificateIds") Set<Integer> certificateIds);

}