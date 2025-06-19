package com.chp.chpers.service;

import com.chp.chpers.dto.DepartmentDTO;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public interface DepartmentService {
    Integer createDepartment(DepartmentDTO.CreateDepartmentRequest dto);
    void updateDepartment(Integer id, DepartmentDTO.UpdateDepartmentRequest dto);  // thêm param id
    void disableDepartment(Integer id);
    DepartmentDTO.DepartmentDetail getDepartmentDetail(Integer id);
    DepartmentDTO.DepartmentListResponse listDepartments();
    void assignUsersToDepartment(Integer departmentId, List<Integer> userIds);


}
