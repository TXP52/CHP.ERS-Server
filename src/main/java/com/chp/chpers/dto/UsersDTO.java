package com.chp.chpers.dto;

import com.chp.chpers.common.constant.ContractTypeEnum;
import com.chp.chpers.common.constant.VerificationStatusEnum;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public class UsersDTO {

    public record UnverifiedCountDTO(
            long certificates,
            long skills,
            long workExperiences,
            long projectParticipations,
            boolean profileVerified
    ) {}


    public record UserInfoDTO(
            Integer id,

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

            @NotNull(message = "Giới tính không được để trống")
            Boolean gender,

            LocalDateTime updatedAt,
            String updatedBy,

            VerificationStatusEnum verificationStatus,
            String verifiedBy,
            LocalDateTime verifiedAt,
            String verificationNotes
    ) {}

    public record EmployeeContractDTO(
            @NotBlank(message = "Số hợp đồng không được để trống")
            String contractNo,

            @NotNull(message = "Loại hợp đồng không được để trống")
            ContractTypeEnum contractType,

            @NotNull(message = "Ngày hiệu lực phải là ngày hiện tại hoặc tương lai")
            @FutureOrPresent(message = "Ngày hiệu lực phải là ngày hiện tại hoặc tương lai")
            LocalDate effectiveDate,

            @NotNull(message = "Ngày hết hạn phải là ngày trong tương lai")
            @Future(message = "Ngày hết hạn phải là ngày trong tương lai")
            LocalDate expiryDate,

            @NotNull(message = "Ngày ký hợp đồng không được để trống")
            LocalDate signDate,

            @URL(message = "URL file hợp đồng không hợp lệ")
            String fileUrl
    ) {}

    // Record for Role
    public record RoleDTO(
            @NotBlank(message = "Tên vai trò không được để trống")
            String roleName
    ) {}

    /**
     * DTO mô tả vai trò của người dùng trong một phòng ban.
     */
    public record DepartmentRoleDTO(
            Integer id,
            String name,
            boolean isHead // True nếu người dùng là trưởng phòng
    ) {}

    /**
     * DTO mô tả vai trò của người dùng trong một công ty.
     */
    public record CompanyRoleDTO(
            Integer id,
            String name,
            boolean isDirector // True nếu người dùng là giám đốc công ty
    ) {}

    /**
     * DTO mô tả vai trò của người dùng trong một dự án.
     */
    public record ProjectRoleDTO(
            Integer id,
            String name,
            String roleName
    ) {}

    /**
     * DTO tổng hợp tất cả các vai trò liên quan đến tổ chức của người dùng.
     */
    public record OrganizationalRolesDTO(
            DepartmentRoleDTO department, // Chỉ có 1 phòng ban chính
            List<CompanyRoleDTO> companies, // Danh sách các công ty tham gia
            List<ProjectRoleDTO> projectManagementRoles // Chỉ liệt kê các vai trò quản lý dự án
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

            String avatarUrl,
            Set<RoleDTO> roles,
            UserInfoDTO userInfo,

            OrganizationalRolesDTO organizationalRoles
    ) {}

    public record UserListDTO(
            Integer userId,
            String username,
            String fullName,
            String email,
            String departmentName,
            String companyName,
            String roleName,
            String avatarUrl,
            Boolean joined

    ) {}

    public record UserSearchItemDTO(
            Integer userId,
            String username,
            String fullName,
            String avatarUrl
    ) {}
}
