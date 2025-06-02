package com.chp.chpers.repository;

import com.chp.chpers.entity.EmployeeContractEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmployeeContractRepository extends JpaRepository<EmployeeContractEntity, Integer> {
    List<EmployeeContractEntity> findByUser_IdAndIsDeletedFalse(Integer userId);

}