package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.ContractsDTO;
import com.chp.chpers.entity.CompanyEntity;
import com.chp.chpers.entity.EmployeeContractEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.CompanyRepository;
import com.chp.chpers.repository.EmployeeContractRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.service.ContractService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ContractServiceImpl implements ContractService {

    private final EmployeeContractRepository contractRepo;
    private final UserRepository userRepo;
    private final CompanyRepository companyRepo;

    @Override @Transactional
    public Integer create(ContractsDTO.CreateContractRequest dto) {
        UserEntity user = userRepo.findById(dto.userId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,"User không tồn tại"));
        CompanyEntity company = companyRepo.findById(dto.companyId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,"Company không tồn tại"));

        EmployeeContractEntity ec = new EmployeeContractEntity();
        copy(dto, ec);                // hàm private bên dưới
        ec.setUser(user);
        ec.setCompany(company);
        ec.setCreatedAt(LocalDateTime.now());
        ec.setCreatedBy(CommonUtils.getCurrentUserName());
        ec.setIsDeleted(false);

        contractRepo.save(ec);
        return ec.getId();
    }

    @Override @Transactional
    public void update(ContractsDTO.UpdateContractRequest dto) {
        EmployeeContractEntity ec = contractRepo
                .findById(dto.contractId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,"Hợp đồng không tồn tại"));

        CompanyEntity company = companyRepo.findById(dto.companyId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,"Company không tồn tại"));

        copy(dto, ec);
        ec.setCompany(company);
        ec.setUpdatedAt(LocalDateTime.now());
        ec.setUpdatedBy(CommonUtils.getCurrentUserName());

        // --- lưu history ---
        ObjectNode snap = CommonUtils.toContractSnapshot(ec);
        ec.setHistory(CommonUtils.appendHistory(ec.getHistory(), snap));
    }

    @Override @Transactional
    public void disable(Integer contractId) {
        EmployeeContractEntity ec = contractRepo
                .findById(contractId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,"Hợp đồng không tồn tại"));

        ec.setIsDeleted(true);
        ec.setUpdatedAt(LocalDateTime.now());
        ec.setUpdatedBy(CommonUtils.getCurrentUserName());
    }

    @Override
    public ContractsDTO.ContractDetail getDetail(Integer contractId) {
        EmployeeContractEntity ec = contractRepo
                .findById(contractId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,"Hợp đồng không tồn tại"));
        String fullName = ec.getUser().getUserInfo().getFirstName()
                + " " + ec.getUser().getUserInfo().getLastName();

        if(ec.getIsDeleted() != null && ec.getIsDeleted()) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Hợp đồng đã bị xóa");
        }
        return new ContractsDTO.ContractDetail(
                ec.getId(),
                ec.getContractNo(),
                ec.getContractType(),
                ec.getEffectiveDate(),
                ec.getExpiryDate(),
                ec.getSignDate(),
                ec.getFileUrl(),
                ec.getCompany().getName(),
                fullName
        );
    }

    @Override
    public ContractsDTO.ContractListResponse listByUser(Integer userId) {
        List<ContractsDTO.ContractListItem> items = contractRepo
                .findByUser_IdAndIsDeletedFalse(userId).stream()
                .map(ec -> new ContractsDTO.ContractListItem(
                        ec.getId(),
                        ec.getContractNo(),
                        ec.getContractType(),
                        ec.getEffectiveDate(),
                        ec.getExpiryDate(),
                        ec.getCompany().getName()
                )).toList();
        return new ContractsDTO.ContractListResponse(items);
    }

    /* ------- helper -------- */
    private static void copy(ContractsDTO.CreateContractRequest src, EmployeeContractEntity dst){
        dst.setContractNo(src.contractNo());
        dst.setContractType(src.contractType());
        dst.setEffectiveDate(src.effectiveDate());
        dst.setExpiryDate(src.expiryDate());
        dst.setSignDate(src.signDate());
        dst.setFileUrl(src.fileUrl());
    }
    private static void copy(ContractsDTO.UpdateContractRequest src, EmployeeContractEntity dst){
        dst.setContractNo(src.contractNo());
        dst.setContractType(src.contractType());
        dst.setEffectiveDate(src.effectiveDate());
        dst.setExpiryDate(src.expiryDate());
        dst.setSignDate(src.signDate());
        dst.setFileUrl(src.fileUrl());
    }
}

