package com.chp.chpers.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public class DepartmentDTO {

    /*---------- Create Request (bỏ id) ----------*/
    public record CreateDepartmentRequest(
            @NotNull(message = "DepartmentHeadId không được để trống")
            Integer departmentHeadId,

            @NotBlank(message = "Mã bộ phận không được để trống")
            String departmentCode,

            @NotBlank(message = "Tên bộ phận không được để trống")
            @Size(max = 255, message = "Tên bộ phận không được vượt quá 255 ký tự")
            String name,

            @Size(max = 500, message = "Mô tả bộ phận không được vượt quá 500 ký tự")
            String description,

            @NotNull(message = "Ngày thành lập không được để trống")
            LocalDate establishedDate
    ) {}

    public record CreateDepartmentPayload(
            Integer departmentHeadId,
            String departmentCode,
            String name,
            String description,
            LocalDate establishedDate,
            UsersDTO.UserSearchItemDTO departmentHead
    ) {}


    /*---------- Update Request (bỏ id) ----------*/
    public record UpdateDepartmentRequest(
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
    public record DepartmentDetail(
            Integer id,
            UsersDTO.UserSearchItemDTO departmentHead,
            String departmentCode,
            String name,
            String description,
            LocalDate establishedDate
    ) {}


    /*---------- List Item ----------*/
    public record DepartmentListItem(
            Integer id,
            String departmentCode,
            String name,
            UsersDTO.UserSearchItemDTO departmentHead
    ) {}


    /*---------- List Response ----------*/
    public record DepartmentListResponse(
            List<DepartmentListItem> departments
    ) {}

    public record AssignUserIdsToDepartmentRequest(
            @NotEmpty(message = "Danh sách UserID không được để trống")
            List<@NotNull(message = "UserID trong danh sách không được null") Integer> userIds
    ) {}

    public record RemoveUsersFromDepartmentRequest(
            @NotEmpty(message = "Danh sách UserID không được để trống")
            List<@NotNull(message = "UserID trong danh sách không được null") Integer> userIds
    ) {}
}