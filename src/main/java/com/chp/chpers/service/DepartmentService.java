package com.chp.chpers.service;

import com.chp.chpers.dto.DepartmentDTO;
import com.fasterxml.jackson.databind.JsonNode;

public interface DepartmentService {
    Integer createDepartment(DepartmentDTO.CreateRequest dto);
    void updateDepartment(Integer id, DepartmentDTO.UpdateRequest dto);  // thêm param id
    void disableDepartment(Integer id);
    DepartmentDTO.Detail getDepartmentDetail(Integer id);
    DepartmentDTO.ListResponse listDepartments();
}
