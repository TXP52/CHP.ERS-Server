package com.chp.chpers.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public class ExperienceDTO {

    public record CreateRequest(
            Integer userSkillId,

            @NotBlank(message = "Tên công ty không được để trống")
            @Size(max = 200)
            String companyName,

            @NotBlank(message = "Role title không được để trống")
            @Size(max = 200)
            String roleTitle,

            @NotNull(message = "Ngày bắt đầu không được để trống")
            LocalDate startDate,

            LocalDate endDate,

            @Size(max = 500)
            String description
    ) {}

    public record UpdateRequest(
            Integer userSkillId,

            @NotBlank(message = "Tên công ty không được để trống")
            @Size(max = 200)
            String companyName,

            @NotBlank(message = "Role title không được để trống")
            @Size(max = 200)
            String roleTitle,

            @NotNull(message = "Ngày bắt đầu không được để trống")
            LocalDate startDate,

            LocalDate endDate,

            @Size(max = 500)
            String description
    ) {}

    public record Detail(
            Integer id,
            Integer userSkillId,
            Integer userId,
            Integer skillId,
            String companyName,
            String roleTitle,
            LocalDate startDate,
            LocalDate endDate,
            String description
    ) {}

    public record ListItem(
            Integer id,
            String companyName,
            String roleTitle,
            LocalDate startDate,
            LocalDate endDate
    ) {}

    public record ListResponse(
            List<ListItem> experiences
    ) {}
}
