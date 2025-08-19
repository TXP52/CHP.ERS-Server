package com.chp.chpers.repository;

import com.chp.chpers.entity.ProjectParticipationEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectParticipationRepository extends JpaRepository<ProjectParticipationEntity, Integer> {

    Page<ProjectParticipationEntity> findByUser_IdAndIsDeletedFalse(Integer userId, Pageable pageable);

    @Query("SELECT DISTINCT p.projectRole FROM ProjectParticipationEntity p WHERE p.projectRole IS NOT NULL AND p.projectRole <> '' ORDER BY p.projectRole")
    List<String> findDistinctProjectRoles();

    boolean existsByProjectCategory_IdAndIsDeletedFalse(Integer projectCategoryId);

    boolean existsByWorkedForCompanyCategory_IdAndIsDeletedFalse(Integer companyCategoryId);


}