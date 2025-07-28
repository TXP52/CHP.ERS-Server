package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ContractTypeEnum;
import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.event.cache.UserContextChangedEvent;
import com.chp.chpers.common.event.user.ContractCreatedEvent;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.util.CommonUtil;
import com.chp.chpers.dto.CompanyDTO;
import com.chp.chpers.dto.ContractsDTO;
import com.chp.chpers.dto.UsersDTO;
import com.chp.chpers.entity.CompanyEntity;
import com.chp.chpers.entity.EmployeeContractEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.CompanyRepository;
import com.chp.chpers.repository.EmployeeContractRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.service.AsyncFileService; // Thêm import
import com.chp.chpers.service.ContractService;
import com.chp.chpers.util.CommonUtils;
import com.chp.chpers.util.FileLocationHelper; // Thêm import
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.transaction.Transactional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile; // Thêm import

import java.io.IOException; // Thêm import
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer; // Thêm import

@Service
public class ContractServiceImpl implements ContractService {

    private final EmployeeContractRepository contractRepo;
    private final UserRepository userRepo;
    private final CompanyRepository companyRepo;
    private final AsyncFileService asyncFileService;
    private final FileLocationHelper fileLocationHelper;
    private final BiConsumer<Integer, String> contractFileUpdater;
    private final ApplicationEventPublisher eventPublisher;

    public ContractServiceImpl(EmployeeContractRepository contractRepo, UserRepository userRepo, CompanyRepository companyRepo, AsyncFileService asyncFileService, FileLocationHelper fileLocationHelper, ApplicationEventPublisher eventPublisher) {
        this.contractRepo = contractRepo;
        this.userRepo = userRepo;
        this.companyRepo = companyRepo;
        this.asyncFileService = asyncFileService;
        this.fileLocationHelper = fileLocationHelper;
        this.eventPublisher = eventPublisher;

        this.contractFileUpdater = (contractId, fileUrl) -> {
            this.contractRepo.findById(contractId).ifPresent(contract -> {
                contract.setFileUrl(fileUrl);
                this.contractRepo.save(contract);
            });
        };
    }

    @Override
    @Transactional
    public Integer create(ContractsDTO.CreateContractRequest dto, MultipartFile file) { // Thay đổi
        UserEntity user = userRepo.findById(dto.userId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "User không tồn tại"));
        CompanyEntity company = companyRepo.findById(dto.companyId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Company không tồn tại"));

        EmployeeContractEntity ec = new EmployeeContractEntity();
        copy(dto, ec);
        ec.setUser(user);
        ec.setCompany(company);
        ec.setCreatedAt(LocalDateTime.now());
        ec.setCreatedBy(CommonUtils.getCurrentUserName());
        ec.setIsDeleted(false);
        ec.setHistory(CommonUtils.MAPPER.createArrayNode());

        // Nếu người dùng dán link trực tiếp và không upload file
        if ((file == null || file.isEmpty()) && dto.fileUrl() != null && !dto.fileUrl().isBlank()) {
            ec.setFileUrl(dto.fileUrl());
        }

        EmployeeContractEntity savedContract = contractRepo.save(ec);

        // Xử lý upload file nếu có
        if (file != null && !file.isEmpty()) {
            try {
                String destinationPath = fileLocationHelper.generateDestinationPath(
                        "users",
                        user.getId(),
                        user.getUsername(),
                        "contracts"
                );
                String newFileName = fileLocationHelper.generateNewFileName(
                        "CONTRACT",
                        savedContract.getId(),
                        savedContract.getContractNo(),
                        file
                );

                asyncFileService.uploadAndAssociateFile(
                        file.getBytes(),
                        newFileName,
                        file.getContentType(),
                        destinationPath,
                        savedContract.getId(),
                        contractFileUpdater
                );
            } catch (IOException e) {
                throw new APIException(ErrorEnum.STORAGE_ERROR, "Lỗi khi đọc file hợp đồng: " + e.getMessage());
            }
        }
        eventPublisher.publishEvent(new UserContextChangedEvent(this, savedContract.getUser().getId()));
        eventPublisher.publishEvent(new ContractCreatedEvent(this, savedContract.getId(), CommonUtils.getCurrentUserName()));

        return savedContract.getId();
    }

    @Override
    @Transactional
    public void update(ContractsDTO.UpdateContractRequest dto, MultipartFile file) { // Thay đổi
        EmployeeContractEntity ec = contractRepo
                .findById(dto.contractId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Hợp đồng không tồn tại"));

        CompanyEntity company = companyRepo.findById(dto.companyId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Company không tồn tại"));

        ObjectNode snap = CommonUtils.toContractSnapshot(ec);
        ec.setHistory(CommonUtils.appendHistory(ec.getHistory(), snap));

        copy(dto, ec);
        ec.setCompany(company);
        ec.setUpdatedAt(LocalDateTime.now());
        ec.setUpdatedBy(CommonUtils.getCurrentUserName());

        // Nếu không có file mới, giữ nguyên URL từ DTO
        if (file == null || file.isEmpty()) {
            ec.setFileUrl(dto.fileUrl());
        }

        contractRepo.save(ec);
        eventPublisher.publishEvent(new UserContextChangedEvent(this, ec.getUser().getId()));


        // Xử lý upload file mới nếu có
        if (file != null && !file.isEmpty()) {
            try {
                String destinationPath = fileLocationHelper.generateDestinationPath(
                        "users",
                        ec.getUser().getId(),
                        ec.getUser().getUsername(),
                        "contracts"
                );
                String newFileName = fileLocationHelper.generateNewFileName(
                        "CONTRACT",
                        ec.getId(),
                        ec.getContractNo(),
                        file
                );

                asyncFileService.uploadAndAssociateFile(
                        file.getBytes(),
                        newFileName,
                        file.getContentType(),
                        destinationPath,
                        ec.getId(),
                        contractFileUpdater
                );
            } catch (IOException e) {
                throw new APIException(ErrorEnum.STORAGE_ERROR, "Lỗi khi đọc file hợp đồng: " + e.getMessage());
            }
        }
    }

    @Override
    public PaginatedResponse<ContractsDTO.ContractListItem> listByUser(
            Integer userId, String searchTerm, int page, int size, String sortBy, String sortDir) {

        // 1. Kiểm tra user tồn tại
        userRepo.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "User không tồn tại"));

        // 2. Xây dựng đối tượng Pageable
        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "effectiveDate" : sortBy);
        sort = "desc".equalsIgnoreCase(sortDir) ? sort.descending() : sort.ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        // 3. Khai báo biến chứa kết quả trang
        Page<EmployeeContractEntity> pageData;

        // 4. Gọi repository dựa trên việc searchTerm có tồn tại hay không
        if (StringUtils.hasText(searchTerm)) {
            // Nếu có tìm kiếm, gọi hàm có ContainingIgnoreCase
            pageData = contractRepo.findByUser_IdAndIsDeletedFalseAndContractNoContainingIgnoreCase(userId, searchTerm, pageable);
        } else {
            // Nếu không, gọi hàm gốc
            pageData = contractRepo.findByUser_IdAndIsDeletedFalse(userId, pageable);
        }

        // 5. Chuyển đổi sang DTO
        var items = pageData.getContent().stream()
                .map(ec -> new ContractsDTO.ContractListItem(
                        ec.getId(),
                        ec.getContractNo(),
                        ec.getContractType(),
                        ec.getEffectiveDate(),
                        ec.getExpiryDate(),
                        ec.getCompany().getName()
                )).toList();

        // 6. Trả về PaginatedResponse
        return PaginatedResponse.<ContractsDTO.ContractListItem>builder()
                .data(items)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }

    // Các phương thức còn lại giữ nguyên
    @Override
    @Transactional
    public void disable(Integer contractId) {
        EmployeeContractEntity ec = contractRepo
                .findById(contractId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Hợp đồng không tồn tại"));

        ec.setIsDeleted(true);
        ec.setUpdatedAt(LocalDateTime.now());
        ec.setUpdatedBy(CommonUtils.getCurrentUserName());
    }

    @Override
    public ContractsDTO.ContractDetail getDetail(Integer contractId) {
        EmployeeContractEntity ec = contractRepo
                .findById(contractId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Hợp đồng không tồn tại"));
        String fullName = ec.getUser().getUserInfo().getFirstName()
                + " " + ec.getUser().getUserInfo().getLastName();

        if (ec.getIsDeleted() != null && ec.getIsDeleted()) {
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

    @Override
    public PaginatedResponse<ContractsDTO.ContractManagementListItem> searchAllContracts(
            Integer userId, Integer companyId, ContractTypeEnum contractType, String status,
            String searchTerm, int page, int size, String sortBy, String sortDir) {

        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "effectiveDate" : sortBy);
        sort = "desc".equalsIgnoreCase(sortDir) ? sort.descending() : sort.ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Specification<EmployeeContractEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            // Join đến bảng user và company để có thể tìm kiếm và sắp xếp
            Join<EmployeeContractEntity, UserEntity> userJoin = root.join("user", JoinType.LEFT);
            Join<EmployeeContractEntity, CompanyEntity> companyJoin = root.join("company", JoinType.LEFT);

            predicates.add(cb.isFalse(root.get("isDeleted")));

            if (userId != null) {
                predicates.add(cb.equal(userJoin.get("id"), userId));
            }
            if (companyId != null) {
                predicates.add(cb.equal(companyJoin.get("id"), companyId));
            }
            if (contractType != null) {
                predicates.add(cb.equal(root.get("contractType"), contractType));
            }
            if (StringUtils.hasText(searchTerm)) {
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("contractNo")), "%" + searchTerm.toLowerCase() + "%"),
                        cb.like(cb.lower(userJoin.get("username")), "%" + searchTerm.toLowerCase() + "%"),
                        cb.like(cb.lower(companyJoin.get("name")), "%" + searchTerm.toLowerCase() + "%")
                ));
            }
            if (StringUtils.hasText(status)) {
                LocalDate today = LocalDate.now();
                if ("active".equalsIgnoreCase(status)) {
                    predicates.add(cb.lessThanOrEqualTo(root.get("effectiveDate"), today));
                    predicates.add(cb.or(
                            cb.isNull(root.get("expiryDate")),
                            cb.greaterThanOrEqualTo(root.get("expiryDate"), today)
                    ));
                } else if ("expired".equalsIgnoreCase(status)) {
                    predicates.add(cb.isNotNull(root.get("expiryDate")));
                    predicates.add(cb.lessThan(root.get("expiryDate"), today));
                }
            }
            // Đảm bảo không có kết quả trùng lặp khi join
            query.distinct(true);
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<EmployeeContractEntity> pageData = contractRepo.findAll(spec, pageable);

        // Map kết quả sang DTO mới
        var items = pageData.getContent().stream()
                .map(ec -> {
                    UserEntity user = ec.getUser();
                    CompanyEntity company = ec.getCompany();

                    UsersDTO.UserSearchItemDTO userDTO = new UsersDTO.UserSearchItemDTO(
                            user.getId(),
                            user.getUsername(),
                            CommonUtil.generateFullName(user.getUserInfo()),
                            user.getAvatarUrl()
                    );

                    CompanyDTO.ListCompanyItem companyDTO = new CompanyDTO.ListCompanyItem(
                            company.getId(),
                            company.getName(),
                            company.getTaxCode(),
                            company.getIndustry(),
                            company.getLogo()
                    );

                    return new ContractsDTO.ContractManagementListItem(
                            ec.getId(),
                            ec.getContractNo(),
                            ec.getContractType(),
                            ec.getEffectiveDate(),
                            ec.getExpiryDate(),
                            userDTO,
                            companyDTO
                    );
                }).toList();

        return PaginatedResponse.<ContractsDTO.ContractManagementListItem>builder()
                .data(items)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }

    @Scheduled(cron = "0 0 8 * * *") // Chạy vào 8h sáng mỗi ngày
    @Transactional
    public void checkAndNotifyExpiringContracts() {
        LocalDate today = LocalDate.now();

        // Các mốc ngày cần kiểm tra
        LocalDate sixtyDaysFromNow = today.plusDays(60);
        LocalDate thirtyDaysFromNow = today.plusDays(30);
        LocalDate sevenDaysFromNow = today.plusDays(7);

        List<EmployeeContractEntity> expiringContracts = contractRepo.findContractsExpiringBetween(today, sixtyDaysFromNow);

        for (EmployeeContractEntity contract : expiringContracts) {
            long daysUntilExpiry = ChronoUnit.DAYS.between(today, contract.getExpiryDate());

            if (daysUntilExpiry == 60 || daysUntilExpiry == 30 || daysUntilExpiry == 7) {
                eventPublisher.publishEvent(new com.chp.chpers.common.event.user.ContractExpiringEvent(this, contract.getId(), daysUntilExpiry));
            }
        }
    }

    /* ------- helper -------- */
    private static void copy(ContractsDTO.CreateContractRequest src, EmployeeContractEntity dst) {
        dst.setContractNo(src.contractNo());
        dst.setContractType(src.contractType());
        dst.setEffectiveDate(src.effectiveDate());
        dst.setExpiryDate(src.expiryDate());
        dst.setSignDate(src.signDate());
        // Không copy fileUrl ở đây nữa vì sẽ được xử lý riêng
    }

    private static void copy(ContractsDTO.UpdateContractRequest src, EmployeeContractEntity dst) {
        dst.setContractNo(src.contractNo());
        dst.setContractType(src.contractType());
        dst.setEffectiveDate(src.effectiveDate());
        dst.setExpiryDate(src.expiryDate());
        dst.setSignDate(src.signDate());
        // Không copy fileUrl ở đây nữa vì sẽ được xử lý riêng
    }
}