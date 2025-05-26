package com.chp.chpers.dto.authz;


public record PermissionResponse(
        Integer id,
        String  name,
        String  description,
        String  groupName
) {}
