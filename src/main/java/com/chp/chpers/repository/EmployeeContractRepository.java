package com.chp.chpers.repository;

import com.chp.chpers.entity.EmployeeContractEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface EmployeeContractRepository extends JpaRepository<EmployeeContractEntity, Integer>, JpaSpecificationExecutor<EmployeeContractEntity> {
    List<EmployeeContractEntity> findByUser_IdAndIsDeletedFalse(Integer userId);

    Page<EmployeeContractEntity> findByUser_IdAndIsDeletedFalse(Integer userId, Pageable pageable);

    Page<EmployeeContractEntity> findByUser_IdAndIsDeletedFalseAndContractNoContainingIgnoreCase(Integer userId, String contractNo, Pageable pageable);

    @Query("SELECT ec FROM EmployeeContractEntity ec WHERE ec.isDeleted = false AND ec.expiryDate BETWEEN :startDate AND :endDate")
    List<EmployeeContractEntity> findContractsExpiringBetween(LocalDate startDate, LocalDate endDate);


}