package com.chp.chpers.repository;

import com.chp.chpers.entity.DepartmentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<DepartmentEntity, Integer> {
    // Lấy tất cả phòng ban chưa xóa
    List<DepartmentEntity> findByIsDeletedFalse();

    // Lấy department theo id & chưa xóa
    DepartmentEntity findByIdAndIsDeletedFalse(Integer id);

    // Kiểm tra xem department có tồn tại theo mã phòng ban và chưa xóa
    boolean existsByDepartmentCodeAndIsDeletedFalse(String departmentCode);

    // Lấy department theo mã phòng ban và chưa xóa
    Optional<DepartmentEntity> findByDepartmentCodeAndIsDeletedFalse(String departmentCode);
}