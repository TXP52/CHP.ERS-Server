package com.chp.chpers.repository;

import com.chp.chpers.entity.CertificateEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor; // Thêm
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository; // Thêm

import java.util.Optional; // Thêm

@Repository // Thêm Annotation Repository
public interface CertificateRepository extends JpaRepository<CertificateEntity, Integer>, JpaSpecificationExecutor<CertificateEntity> { // Kế thừa JpaSpecificationExecutor

    // List theo user, chỉ những isDeleted=false, fetch template để tránh N+1 trong list DTO
    @Query("SELECT c FROM CertificateEntity c LEFT JOIN FETCH c.template WHERE c.user.id = :userId AND c.isDeleted = false")
    Page<CertificateEntity> findByUser_IdAndIsDeletedFalse(@Param("userId") Integer userId, Pageable pageable);

    // Ghi đè findById để fetch thêm thông tin nếu cần cho getCertificateDetail
    // Hoặc tạo một method mới với JOIN FETCH đầy đủ hơn
    @Query("SELECT c FROM CertificateEntity c " +
            "LEFT JOIN FETCH c.user u " +
            "LEFT JOIN FETCH c.template t " +
            "LEFT JOIN FETCH c.tags " +
            // "LEFT JOIN FETCH c.validatedUserSkills vus LEFT JOIN FETCH vus.userSkill us LEFT JOIN FETCH us.skill " + // Fetch sâu có thể gây Cartesian Product
            "WHERE c.id = :id AND c.isDeleted = false")
    Optional<CertificateEntity> findByIdAndIsDeletedFalse(@Param("id") Integer id);

    // Query này đã được thêm vào UserCertificateValidatesUserSkillRepository
    // Nhưng để tiện cho CertificateService, có thể viết một query tương đương ở đây
    // hoặc gọi service của UserCertificateValidatesUserSkillRepository.
    // Để tránh query phức tạp trực tiếp ở đây, sẽ tốt hơn nếu CertificateService
    // sử dụng UserCertificateValidatesUserSkillRepository để lấy danh sách ID certificate
    // rồi mới query CertificateEntity bằng các ID đó.
    // Tuy nhiên, để sửa lỗi trực tiếp như bạn báo, tạm thời định nghĩa nó ở đây:
    @Query("SELECT ucvs.userCertificate FROM UserCertificateValidatesUserSkill ucvs " +
            "WHERE ucvs.userSkill.id = :userSkillId AND ucvs.userCertificate.isDeleted = false")
    Page<CertificateEntity> findByUserSkillIdViaValidationLink(@Param("userSkillId") Integer userSkillId, Pageable pageable);


    // Tìm các CertificateEntity của một User, có tag cụ thể
    @Query("SELECT DISTINCT c FROM CertificateEntity c JOIN FETCH c.tags t " +
            "WHERE c.user.id = :userId AND t.name = :tagName AND c.isDeleted = false")
    Page<CertificateEntity> findByUser_IdAndTagNameAndIsDeletedFalse(@Param("userId") Integer userId, @Param("tagName") String tagName, Pageable pageable);
}