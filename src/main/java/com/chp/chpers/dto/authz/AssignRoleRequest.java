package com.chp.chpers.dto.authz;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record AssignRoleRequest(
        @NotNull Integer userId,
        @NotEmpty List<@NotNull Integer> roleIds
) {}
