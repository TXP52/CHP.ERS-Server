package com.chp.chpers.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public class DepartmentDTO {

    /*---------- Create Request (bỏ id) ----------*/
    public record CreateRequest(
            @NotNull(message = "DepartmentHeadId không được để trống")
            Integer departmentHeadId,

            @NotBlank(message = "Mã bộ phận không được để trống")
            String departmentCode,

            @NotBlank(message = "Tên bộ phận không được để trống")
            String name,

            String description,

            @NotNull(message = "Ngày thành lập không được để trống")
            LocalDate establishedDate
    ) {}


    /*---------- Update Request (bỏ id) ----------*/
    public record UpdateRequest(
            @NotNull(message = "DepartmentHeadId không được để trống")
            Integer departmentHeadId,

            @NotBlank(message = "Mã bộ phận không được để trống")
            String departmentCode,

            @NotBlank(message = "Tên bộ phận không được để trống")
            String name,

            String description,

            @NotNull(message = "Ngày thành lập không được để trống")
            LocalDate establishedDate
    ) {}


    /*---------- Detail Response ----------*/
    public record Detail(
            Integer id,
            Integer departmentHeadId,
            String departmentHeadFullName,
            String departmentCode,
            String name,
            String description,
            LocalDate establishedDate
    ) {}


    /*---------- List Item ----------*/
    public record ListItem(
            Integer id,
            String departmentCode,
            String name
    ) {}


    /*---------- List Response ----------*/
    public record ListResponse(
            List<ListItem> departments
    ) {}
}
