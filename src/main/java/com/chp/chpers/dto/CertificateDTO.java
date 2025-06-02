package com.chp.chpers.dto;

import com.chp.chpers.common.constant.CertificateTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public class CertificateDTO {

    public record CreateRequest(
            // Nếu muốn bắt buộc phải liên kết skill, thêm @NotNull
            Integer userSkillId,

            @NotNull(message = "Loại chứng chỉ không được để trống")
            CertificateTypeEnum certificateType,

            @NotBlank(message = "Tên chứng chỉ không được để trống")
            @Size(max = 200)
            String name,

            @Size(max = 200)
            String institution,

            @NotNull(message = "Ngày cấp không được để trống")
            LocalDate issueDate,

            LocalDate expiryDate
    ) {}

    public record UpdateRequest(
            Integer userSkillId,

            @NotNull(message = "Loại chứng chỉ không được để trống")
            CertificateTypeEnum certificateType,

            @NotBlank(message = "Tên chứng chỉ không được để trống")
            @Size(max = 200)
            String name,

            @Size(max = 200)
            String institution,

            @NotNull(message = "Ngày cấp không được để trống")
            LocalDate issueDate,

            LocalDate expiryDate
    ) {}

    public record Detail(
            Integer id,
            Integer userSkillId,
            Integer userId,
            Integer skillId,
            CertificateTypeEnum certificateType,
            String name,
            String institution,
            LocalDate issueDate,
            LocalDate expiryDate
    ) {}

    public record ListItem(
            Integer id,
            CertificateTypeEnum certificateType,
            String name,
            String institution,
            LocalDate issueDate,
            LocalDate expiryDate
    ) {}

    public record ListResponse(
            List<ListItem> certificates
    ) {}
}
