package com.chp.chpers.dto.authz;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record AssignPermissionRequest(
        @NotNull Integer userId,
        @NotEmpty List<@NotNull Integer> permissionIds
) {}
