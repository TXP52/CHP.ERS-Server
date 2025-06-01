package com.chp.chpers.service;

import com.chp.chpers.dto.ContractsDTO;

public interface ContractService {
    Integer create(ContractsDTO.CreateRequest dto);          // trả về id mới
    void update(ContractsDTO.UpdateRequest dto);
    void disable(Integer contractId);        // mềm: set isDeleted = true
    ContractsDTO.Detail getDetail(Integer contractId);
    ContractsDTO.ListResponse listByUser(Integer userId);
}

