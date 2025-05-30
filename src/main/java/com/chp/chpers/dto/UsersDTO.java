package com.chp.chpers.dto;

import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

public class UsersDTO {

    // Record for User Info with more fields
    public record UserInfoDTO(
            @NotBlank(message = "Họ không được để trống")
            String firstName,

            @NotBlank(message = "Tên không được để trống")
            String lastName,

            @NotBlank(message = "Địa chỉ không được để trống")
            String address,

            @Pattern(regexp = "^[0-9]{10,15}$", message = "Số điện thoại không hợp lệ")
            String phone,

            @Past(message = "Ngày sinh phải là ngày trong quá khứ")
            LocalDate dateOfBirth,

            @NotBlank(message = "Số CMND/CCCD không được để trống")
            String identification,

            @Past(message = "Ngày cấp CMND/CCCD phải là ngày trong quá khứ")
            LocalDate identificationIssueDate,

            @NotBlank(message = "Nơi cấp CMND/CCCD không được để trống")
            String identificationIssuePlace,

            @Future(message = "Ngày hết hạn CMND/CCCD phải là ngày trong tương lai")
            LocalDate identificationExpiryDate,

            @NotBlank(message = "Số bảo hiểm không được để trống")
            String insuranceId,

            @NotBlank(message = "Mã số thuế không được để trống")
            String taxId,

            @NotBlank(message = "Giới tính không được để trống")
            Boolean gender,

            LocalDateTime updatedAt,
            String updatedBy
    ) {}

    // Record for Employee Contract
    public record EmployeeContractDTO(
            @NotBlank(message = "Số hợp đồng không được để trống")
            String contractNo,

            @FutureOrPresent(message = "Ngày hiệu lực phải là ngày hiện tại hoặc ngày trong tương lai")
            LocalDate effectiveDate,

            @Future(message = "Ngày hết hạn phải là ngày trong tương lai")
            LocalDate expiryDate,

            String signBy,

            @PositiveOrZero(message = "Lương cơ bản phải là số dương hoặc 0")
            BigDecimal basicSalary,

            @URL(message = "URL file hợp đồng không hợp lệ")
            String fileUrl
    ) {}

    // Record for Role
    public record RoleDTO(
            @NotBlank(message = "Tên vai trò không được để trống")
            String roleName
    ) {}

    // Main UserDTO class to aggregate User, Info, Contracts, and Role
    public record UserDTO(
            @NotNull(message = "ID người dùng không được để trống")
            Integer userId,

            @NotBlank(message = "Tên người dùng không được để trống")
            String username,

            @NotBlank(message = "Email không được để trống")
            @Email(message = "Email không hợp lệ")
            String email,

            Set<RoleDTO> roles,

            UserInfoDTO userInfo,

            Set<EmployeeContractDTO> contracts
    ) {}

    public record UserListDTO(
            Integer userId,
            String username,
            String fullName,
            String email,
            String departmentName,
            String companyName,
            String roleName
    ) {}
}
