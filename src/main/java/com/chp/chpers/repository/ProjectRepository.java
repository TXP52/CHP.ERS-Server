package com.chp.chpers.repository;

import com.chp.chpers.entity.ProjectEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface ProjectRepository extends JpaRepository<ProjectEntity, Integer>, JpaSpecificationExecutor<ProjectEntity> {
    //Lấy tất cả dự án chưa xóa
    List<ProjectEntity> findByIsDeletedFalse();

    //Lấy dự án theo id và chưa xóa
    ProjectEntity findByIdAndIsDeletedFalse(Integer id);

    List<ProjectEntity> findByCodeStartingWith(String prefix);

    //Lấy danh sách dự án con theo id của dự án cha
    List<ProjectEntity> findByParent_IdAndIsDeletedFalse(Integer parentId);
}
