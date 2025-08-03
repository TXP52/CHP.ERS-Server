package com.chp.chpers.service;

import com.chp.chpers.dto.DepartmentDTO;
import com.chp.chpers.dto.UsersDTO;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public interface DepartmentService {
    Integer createDepartment(DepartmentDTO.CreateDepartmentPayload dto);
    void updateDepartment(Integer id, DepartmentDTO.UpdateDepartmentRequest dto);  // thêm param id
    void disableDepartment(Integer id);
    DepartmentDTO.DepartmentDetail getDepartmentDetail(Integer id);
    DepartmentDTO.DepartmentListResponse listDepartments();
    void assignUsersToDepartment(Integer departmentId, List<Integer> userIds);
    List<UsersDTO.UserSearchItemDTO> getUsersByDepartment(Integer departmentId);
    void removeUsersFromDepartment(Integer departmentId, List<Integer> userIds);

}