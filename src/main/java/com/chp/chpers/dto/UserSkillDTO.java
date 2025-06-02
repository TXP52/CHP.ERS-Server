package com.chp.chpers.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public class UserSkillDTO {

    public record CreateRequest(
            @NotNull(message = "UserId không được để trống")
            Integer userId,

            @NotNull(message = "SkillId không được để trống")
            Integer skillId,

            @Size(max = 50, message = "Độ dài description không quá 50 ký tự")
            String description
    ) {}

    public record UpdateRequest(
            @Size(max = 50, message = "Độ dài description không quá 50 ký tự")
            String description
    ) {}

    public record Detail(
            Integer id,
            Integer userId,
            Integer skillId,
            String skillName,
            String description
    ) {}

    public record ListItem(
            Integer id,
            Integer skillId,
            String skillName,
            String description
    ) {}

    public record ListResponse(
            List<ListItem> userSkills
    ) {}
}
