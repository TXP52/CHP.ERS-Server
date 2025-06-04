package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.UsersDTO;
import com.chp.chpers.entity.*;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.EmployeeContractRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.service.UserService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.node.ArrayNode;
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

    private final UserRepository userRepository;
    private final EmployeeContractRepository employeeContractRepository;

    // Lấy chi tiết thông tin người dùng
    @Override
    public UsersDTO.UserDTO getUserDetail(Integer userId) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng với ID " + userId));

        UserInfoEntity info = user.getUserInfo();
        UsersDTO.UserInfoDTO infoDto = new UsersDTO.UserInfoDTO(
                info != null ? info.getFirstName() : null,
                info != null ? info.getLastName() : null,
                info != null ? info.getAddress() : null,
                info != null ? info.getPhone() : null,
                info != null ? info.getDateOfBirth() : null,
                info != null ? info.getIdentification() : null,
                info != null ? info.getIdentificationIssueDate() : null,
                info != null ? info.getIdentificationIssuePlace() : null,
                info != null ? info.getIdentificationExpiryDate() : null,
                info != null ? info.getInsuranceId() : null,
                info != null ? info.getTaxId() : null,
                info != null ? info.getGender() : null,
                info != null ? info.getUpdatedAt() : null,
                info != null ? info.getUpdatedBy() : null
        );

        return new UsersDTO.UserDTO(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRoles().stream().map(role -> new UsersDTO.RoleDTO(role.getName())).collect(Collectors.toSet()),
                infoDto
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
    public void updateUser(Integer userId, UsersDTO.UserInfoDTO dto) {

        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy user ID " + userId));

        UserInfoEntity ui = user.getUserInfo();
        if (ui == null) throw new APIException(ErrorEnum.INVALID_REQUEST,"User chưa có UserInfo");

        /*---- 1. Lưu snapshot vào history (JsonNode) ----*/
        ObjectNode snap = CommonUtils.toUserInfoSnapshot(ui);
        ArrayNode newHistory = CommonUtils.appendHistory(ui.getHistory(), snap);
        ui.setHistory(newHistory);          // set trực tiếp JsonNode

        /*---- 2. Cập nhật field ----*/
        ui.setFirstName(dto.firstName());
        ui.setLastName(dto.lastName());
        ui.setAddress(dto.address());
        ui.setPhone(dto.phone());
        ui.setDateOfBirth(dto.dateOfBirth());
        ui.setIdentification(dto.identification());
        ui.setIdentificationIssueDate(dto.identificationIssueDate());
        ui.setIdentificationIssuePlace(dto.identificationIssuePlace());
        ui.setIdentificationExpiryDate(dto.identificationExpiryDate());
        ui.setInsuranceId(dto.insuranceId());
        ui.setTaxId(dto.taxId());
        ui.setGender(dto.gender());
        ui.setUpdatedAt(LocalDateTime.now());
        ui.setUpdatedBy(CommonUtils.getCurrentUserName());

        userRepository.save(user);          // Hibernate sẽ flush JsonNode → jsonb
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
