package com.chp.chpers.service;

import com.chp.chpers.common.constant.ContractTypeEnum;
import com.chp.chpers.dto.ContractsDTO;
import com.chp.chpers.model.PaginatedResponse;
import org.springframework.web.multipart.MultipartFile; // Thêm import

public interface ContractService {
    Integer create(ContractsDTO.CreateContractRequest dto, MultipartFile file);

    void update(ContractsDTO.UpdateContractRequest dto, MultipartFile file);

    void disable(Integer contractId);

    ContractsDTO.ContractDetail getDetail(Integer contractId);

    ContractsDTO.ContractListResponse listByUser(Integer userId);

    PaginatedResponse<ContractsDTO.ContractListItem> listByUser(
            Integer userId,
            String searchTerm,
            int page,
            int size,
            String sortBy,
            String sortDir
    );

    PaginatedResponse<ContractsDTO.ContractManagementListItem> searchAllContracts(
            Integer userId,
            Integer companyId,
            ContractTypeEnum contractType,
            String status,
            String searchTerm,
            int page,
            int size,
            String sortBy,
            String sortDir
    );
}