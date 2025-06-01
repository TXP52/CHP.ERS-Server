package com.chp.chpers.repository;

import com.chp.chpers.entity.DepartmentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DepartmentEntityRepository extends JpaRepository<DepartmentEntity, Integer> {
    // Lấy tất cả phòng ban chưa xóa
    List<DepartmentEntity> findByIsDeletedFalse();

    // Lấy department theo id & chưa xóa
    DepartmentEntity findByIdAndIsDeletedFalse(Integer id);
}