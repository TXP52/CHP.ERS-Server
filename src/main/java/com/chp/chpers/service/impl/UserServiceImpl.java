package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.UsersDTO;
import com.chp.chpers.entity.CompanyEntity;
import com.chp.chpers.entity.EmployeeContractEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.EmployeeContractEntityRepository;
import com.chp.chpers.repository.UserEntityRepository;
import com.chp.chpers.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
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
                ),
                employeeContractRepository.findByUser(user).stream()
                        .map(contract -> new UsersDTO.EmployeeContractDTO(
                                contract.getContractNo(),
                                contract.getEffectiveDate(),
                                contract.getExpiryDate(),
                                contract.getSignBy(),
                                contract.getBasicSalary(),
                                contract.getFileUrl()
                        ))
                        .collect(Collectors.toSet())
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
        var sort = Sort.by(sortBy);
        sort = "asc".equalsIgnoreCase(sortDir) ? sort.ascending() : sort.descending();
        var pageable = PageRequest.of(page, size, sort);

        // Fetch users
        List<UserEntity> users = userRepository.findAll(pageable).getContent();

        // Filter and map to DTO
        List<UsersDTO.UserListDTO> userList = users.stream()
                .filter(user -> (role == null || user.getRoles().stream().anyMatch(r -> r.getName().equals(role))) &&
                        (department == null || user.getDepartment().getName().equals(department)) &&
                        (company == null || user.getDirectedCompanies().stream().anyMatch(c -> c.getName().equals(company))))
                .map(user -> new UsersDTO.UserListDTO(
                        user.getId(),
                        user.getUsername(),
                        user.getUserInfo().getFirstName() + " " + user.getUserInfo().getLastName(),
                        user.getEmail(),
                        user.getDepartment().getName(),
                        user.getDirectedCompanies().stream().map(CompanyEntity::getName).collect(Collectors.joining(",")), // Fetch company name from directedCompanies
                        user.getRoles().stream().map(roleEntity -> roleEntity.getName()).collect(Collectors.joining(","))
                ))
                .collect(Collectors.toList());

        long totalItems = userRepository.count();
        int totalPages = (int) Math.ceil((double) totalItems / size);

        return new PaginatedResponse<>(userList, page, size, totalItems, totalPages);
    }


    // Cập nhật thông tin người dùng
    @Override
    public void updateUser(Integer userId, UsersDTO.UserDTO userDTO) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng với ID " + userId));

        user.setUsername(userDTO.username());
        user.setEmail(userDTO.email());
        user.getUserInfo().setFirstName(userDTO.userInfo().firstName());
        user.getUserInfo().setLastName(userDTO.userInfo().lastName());
        user.getUserInfo().setAddress(userDTO.userInfo().address());
        user.getUserInfo().setPhone(userDTO.userInfo().phone());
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
        contract.setSignBy(employeeContractDTO.signBy());
        contract.setBasicSalary(employeeContractDTO.basicSalary());
        contract.setFileUrl(employeeContractDTO.fileUrl());

        employeeContractRepository.save(contract);
    }
}
