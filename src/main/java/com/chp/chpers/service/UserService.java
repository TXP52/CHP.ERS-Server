package com.chp.chpers.service;

import com.chp.chpers.dto.FilterOptionsDTO;
import com.chp.chpers.dto.UserSearchRequestDTO;
import com.chp.chpers.dto.UsersDTO;
import com.chp.chpers.dto.UsersDTO.UserDTO;
import com.chp.chpers.dto.UsersDTO.UserListDTO;
import com.chp.chpers.model.PaginatedResponse;

public interface UserService {

    // Lấy chi tiết thông tin người dùng
    UserDTO getUserDetail(Integer userId);

    // Lấy danh sách người dùng với filter, sort, search theo role, company, department
    PaginatedResponse<UserListDTO> getUserList(
            Integer roleId,
            Integer departmentId,
            Integer companyId,
            String sortBy,
            String sortDir,
            int page,
            int size
    );

    // Cập nhật thông tin người dùng
    void updateUser(Integer userId, UsersDTO.UserInfoDTO userDTO);

    // Cập nhật thông tin hợp đồng của người dùng
    void updateUserContract(Integer userId, UsersDTO.EmployeeContractDTO employeeContractDTO);

    PaginatedResponse<UserListDTO> searchUsersUnified(
            String searchTerm,
            String searchBy,
            int page,
            int size,
            String sortBy,
            String sortDir,
            Integer roleId,
            Integer departmentId,
            Integer companyId
    );


    FilterOptionsDTO.FilterOptionsResponse getFilterOptions();

    // API Lọc chính
    PaginatedResponse<UsersDTO.UserListDTO> searchUsers(UserSearchRequestDTO.UserSearchRequest request);

    UsersDTO.UnverifiedCountDTO getUnverifiedCounts(Integer userId);
}
