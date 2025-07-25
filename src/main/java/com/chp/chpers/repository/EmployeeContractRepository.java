package com.chp.chpers.repository;

import com.chp.chpers.entity.EmployeeContractEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmployeeContractRepository extends JpaRepository<EmployeeContractEntity, Integer> {
    List<EmployeeContractEntity> findByUser_IdAndIsDeletedFalse(Integer userId);

    Page<EmployeeContractEntity> findByUser_IdAndIsDeletedFalse(Integer userId, Pageable pageable);

    Page<EmployeeContractEntity> findByUser_IdAndIsDeletedFalseAndContractNoContainingIgnoreCase(Integer userId, String contractNo, Pageable pageable);



}