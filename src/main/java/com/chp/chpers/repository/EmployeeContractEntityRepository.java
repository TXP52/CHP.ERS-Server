package com.chp.chpers.repository;

import com.chp.chpers.entity.EmployeeContractEntity;
import com.chp.chpers.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Arrays;
import java.util.Optional;

public interface EmployeeContractEntityRepository extends JpaRepository<EmployeeContractEntity, Integer> {
    Optional<EmployeeContractEntity> findByUser(UserEntity user);
}