package com.chp.chpers.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;

public class SkillDTO {

    public record CreateRequest(
            @NotBlank(message = "Tên kỹ năng không được để trống")
            String name,

            String description
    ) {}

    public record UpdateRequest(
            @NotBlank(message = "Tên kỹ năng không được để trống")
            String name,

            String description
    ) {}

    public record Detail(
            Integer id,
            String name,
            String description
    ) {}

    public record ListItem(
            Integer id,
            String name
    ) {}

    public record ListResponse(
            List<ListItem> skills
    ) {}
}
