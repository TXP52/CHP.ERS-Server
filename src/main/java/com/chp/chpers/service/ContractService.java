package com.chp.chpers.service;

import com.chp.chpers.dto.ContractsDTO;

public interface ContractService {
    Integer create(ContractsDTO.CreateContractRequest dto);          // trả về id mới
    void update(ContractsDTO.UpdateContractRequest dto);
    void disable(Integer contractId);        // mềm: set isDeleted = true
    ContractsDTO.ContractDetail getDetail(Integer contractId);
    ContractsDTO.ContractListResponse listByUser(Integer userId);
}

