package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.UsersDTO;
import com.chp.chpers.entity.CompanyEntity;
import com.chp.chpers.entity.EmployeeContractEntity;
import com.chp.chpers.entity.RoleEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.EmployeeContractEntityRepository;
import com.chp.chpers.repository.UserEntityRepository;
import com.chp.chpers.service.UserService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserEntityRepository userRepository;
    private final EmployeeContractEntityRepository employeeContractRepository;

    // Lấy chi tiết thông tin người dùng
    @Override
    public UsersDTO.UserDTO getUserDetail(Integer userId) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng với ID " + userId));

        return new UsersDTO.UserDTO(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRoles().stream().map(role -> new UsersDTO.RoleDTO(role.getName())).collect(Collectors.toSet()),
                new UsersDTO.UserInfoDTO(
                        user.getUserInfo().getFirstName(),
                        user.getUserInfo().getLastName(),
                        user.getUserInfo().getAddress(),
                        user.getUserInfo().getPhone(),
                        user.getUserInfo().getDateOfBirth(),
                        user.getUserInfo().getIdentification(),
                        user.getUserInfo().getIdentificationIssueDate(),
                        user.getUserInfo().getIdentificationIssuePlace(),
                        user.getUserInfo().getIdentificationExpiryDate(),
                        user.getUserInfo().getInsuranceId(),
                        user.getUserInfo().getTaxId(),
                        user.getUserInfo().getGender(),
                        user.getUserInfo().getUpdatedAt(),
                        user.getUserInfo().getUpdatedBy()
                )
        );
    }



    @Override
    public PaginatedResponse<UsersDTO.UserListDTO> getUserList(
            String role,
            String department,
            String company,
            String sortBy,
            String sortDir,
            int page,
            int size
    ) {
        // 1. Xây dựng Sort/Pageable
        Sort sort = Sort.by(sortBy);
        sort = "asc".equalsIgnoreCase(sortDir) ? sort.ascending() : sort.descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        // 2. Lấy page từ repository (chưa filter) - lưu ý: pagination vẫn theo tổng số bản ghi
        Page<UserEntity> pageUsers = userRepository.findAll(pageable);
        List<UserEntity> users = pageUsers.getContent();

        // 3. Lọc và chuyển sang DTO (sử dụng null-safe checks)
        List<UsersDTO.UserListDTO> userList = users.stream()
                .filter(user -> {
                    // (A) Lọc theo role nếu parameter role != null
                    boolean matchesRole = true;
                    if (role != null) {
                        // Nếu user.getRoles() là null hoặc r.getName() không khớp, matchesRole = false
                        if (user.getRoles() == null || user.getRoles().isEmpty()) {
                            matchesRole = false;
                        } else {
                            matchesRole = user.getRoles().stream()
                                    .anyMatch(r -> r != null && role.equals(r.getName()));
                        }
                    }

                    // (B) Lọc theo department nếu parameter department != null
                    boolean matchesDept = true;
                    if (department != null) {
                        matchesDept = user.getDepartment() != null
                                && department.equals(user.getDepartment().getName());
                    }

                    // (C) Lọc theo company nếu parameter company != null
                    boolean matchesCompany = true;
                    if (company != null) {
                        if (user.getDirectedCompanies() == null || user.getDirectedCompanies().isEmpty()) {
                            matchesCompany = false;
                        } else {
                            matchesCompany = user.getDirectedCompanies().stream()
                                    .anyMatch(c -> c != null && company.equals(c.getName()));
                        }
                    }

                    return matchesRole && matchesDept && matchesCompany;
                })
                .map(user -> {
                    // Xây dựng fullName một cách an toàn (nếu userInfo null, trả chuỗi rỗng hoặc username)
                    String fullName;
                    if (user.getUserInfo() != null) {
                        String fn = user.getUserInfo().getFirstName();
                        String ln = user.getUserInfo().getLastName();
                        // nếu cả firstName và lastName đều null thì fullName = ""
                        if (fn == null && ln == null) {
                            fullName = "";
                        } else if (fn == null) {
                            fullName = ln;
                        } else if (ln == null) {
                            fullName = fn;
                        } else {
                            fullName = fn + " " + ln;
                        }
                    } else {
                        fullName = "";
                    }

                    // Lấy tên department an toàn
                    String deptName = (user.getDepartment() != null)
                            ? user.getDepartment().getName()
                            : "";

                    // Lấy danh sách company (directedCompanies) an toàn
                    String companies = "";
                    if (user.getDirectedCompanies() != null && !user.getDirectedCompanies().isEmpty()) {
                        companies = user.getDirectedCompanies().stream()
                                .filter(Objects::nonNull)
                                .map(CompanyEntity::getName)
                                .filter(Objects::nonNull)
                                .collect(Collectors.joining(","));
                    }

                    // Lấy danh sách role names an toàn
                    String roleNames = "";
                    if (user.getRoles() != null && !user.getRoles().isEmpty()) {
                        roleNames = user.getRoles().stream()
                                .filter(Objects::nonNull)
                                .map(RoleEntity::getName)
                                .filter(Objects::nonNull)
                                .collect(Collectors.joining(","));
                    }

                    return new UsersDTO.UserListDTO(
                            user.getId(),
                            user.getUsername(),
                            fullName,
                            user.getEmail(),
                            deptName,
                            companies,
                            roleNames
                    );
                })
                .collect(Collectors.toList());

        // 4. Tính toán tổng số bản ghi (totalItems) và số trang (totalPages)
        long totalItems = userRepository.count();
        int totalPages = (int) Math.ceil((double) totalItems / size);

        // 5. Trả về kết quả
        return new PaginatedResponse<>(
                userList,
                page,
                size,
                totalItems,
                totalPages
        );
    }

    @Transactional
    @Override
    public void updateUser(Integer userId, UsersDTO.UserInfoDTO userDTO) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng với ID " + userId));


        user.getUserInfo().setFirstName(userDTO.firstName());
        user.getUserInfo().setLastName(userDTO.lastName());
        user.getUserInfo().setAddress(userDTO.address());
        user.getUserInfo().setPhone(userDTO.phone());
        user.getUserInfo().setDateOfBirth(userDTO.dateOfBirth());
        user.getUserInfo().setIdentification(userDTO.identification());
        user.getUserInfo().setIdentificationIssueDate(userDTO.identificationIssueDate());
        user.getUserInfo().setIdentificationIssuePlace(userDTO.identificationIssuePlace());
        user.getUserInfo().setIdentificationExpiryDate(userDTO.identificationExpiryDate());
        user.getUserInfo().setInsuranceId(userDTO.insuranceId());
        user.getUserInfo().setTaxId(userDTO.taxId());
        user.getUserInfo().setGender(userDTO.gender());
        user.getUserInfo().setUpdatedAt(LocalDateTime.now());
        user.getUserInfo().setUpdatedBy(CommonUtils.getCurrentUserName());

        String existingHistory = user.getUserInfo().getHistory();

        ObjectNode snapshotNode = CommonUtils.toUserInfoSnapshot(user.getUserInfo());

        String newHistoryJson = CommonUtils.appendHistory(existingHistory, snapshotNode);
        user.getUserInfo().setHistory(newHistoryJson);


        userRepository.save(user);



    }

    // Cập nhật thông tin hợp đồng của người dùng
    @Override
    public void updateUserContract(Integer userId, UsersDTO.EmployeeContractDTO employeeContractDTO) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng với ID " + userId));

        EmployeeContractEntity contract = new EmployeeContractEntity();
        contract.setUser(user);
        contract.setContractNo(employeeContractDTO.contractNo());
        contract.setEffectiveDate(employeeContractDTO.effectiveDate());
        contract.setExpiryDate(employeeContractDTO.expiryDate());
        contract.setFileUrl(employeeContractDTO.fileUrl());

        employeeContractRepository.save(contract);
    }
}
