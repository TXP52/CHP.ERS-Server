package com.chp.chpers.repository;

import com.chp.chpers.entity.HttpTraceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HttpTraceEntityRepository extends JpaRepository<HttpTraceEntity, Integer> {
}