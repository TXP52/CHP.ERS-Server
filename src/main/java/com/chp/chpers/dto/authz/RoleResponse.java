package com.chp.chpers.dto.authz;

import java.util.List;

public record RoleResponse(
        Integer id,
        String  name,
        String  description,
        List<String> permissions
) {}
