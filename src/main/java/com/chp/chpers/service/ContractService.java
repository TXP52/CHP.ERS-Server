package com.chp.chpers.service;

import com.chp.chpers.dto.ContractsDTO;
import org.springframework.web.multipart.MultipartFile; // Thêm import

public interface ContractService {
    Integer create(ContractsDTO.CreateContractRequest dto, MultipartFile file);

    void update(ContractsDTO.UpdateContractRequest dto, MultipartFile file);

    void disable(Integer contractId);
    ContractsDTO.ContractDetail getDetail(Integer contractId);
    ContractsDTO.ContractListResponse listByUser(Integer userId);
}