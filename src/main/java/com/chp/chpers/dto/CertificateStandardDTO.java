package com.chp.chpers.dto;

import com.chp.chpers.common.constant.CertificateTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Set;

// <<< THAY ĐỔI: Đổi tên file và các record bên trong
public class CertificateStandardDTO {

    public record CreateStandardRequest(
            @NotBlank(message = "Tên chuẩn không được để trống")
            @Size(max = 255, message = "Tên chứng chỉ tiêu chuẩn không quá 255 ký tự")
            String name,

            @Size(max = 1000, message = "Mô tả chứng chỉ tiêu chuẩn không quá 1000 ký tự")
            String description,

            @Size(max = 255)
            String issuingOrganization, // Optional

            CertificateTypeEnum type,
            Set<Integer> validatedSkillIds
    ) {}

    public record UpdateStandardRequest(
            @NotBlank(message = "Tên chuẩn không được để trống")
            @Size(max = 255)
            String name,

            @Size(max = 1000)
            String description,

            @Size(max = 255)
            String issuingOrganization,

            CertificateTypeEnum type,
            Set<Integer> validatedSkillIds
    ) {}

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class StandardDetail {
        private Integer id;
        private String name;
        private String description;
        private String issuingOrganization;
        private CertificateTypeEnum type;
        private Set<SkillDTO.SkillListItem> validatedSkills;
        private LocalDateTime createdAt;
        private String createdBy;
        private LocalDateTime updatedAt;
        private String updatedBy;
        private Integer version;
        private Boolean isDeleted;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class StandardListItem {
        private Integer id;
        private String name;
        private String issuingOrganization;
        private CertificateTypeEnum type;
        private Boolean isDeleted;
    }
}