package com.chp.chpers.repository;

import com.chp.chpers.entity.ClientEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClientEntityRepository extends JpaRepository<ClientEntity, Integer> {
}