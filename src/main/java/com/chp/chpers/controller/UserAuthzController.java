package com.chp.chpers.controller;

import com.chp.chpers.dto.authz.AssignPermissionRequest;
import com.chp.chpers.dto.authz.AssignRoleRequest;
import com.chp.chpers.service.AuthzService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/authz/users")
@RequiredArgsConstructor
public class UserAuthzController {

    private final AuthzService permissionService;

    /* ---------- ASSIGN ROLES ---------- */
    @PostMapping("/roles")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasPermission(null,'ACL_USER_ASSIGN_ROLE')")
    public void assignRoles(@Valid @RequestBody AssignRoleRequest req) {
        permissionService.assignRoles(req);
    }

    /* ---------- ASSIGN PERMISSIONS ---------- */
    @PostMapping("/permissions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasPermission(null,'ACL_USER_ASSIGN_PERMISSION')")
    public void assignPermissions(@Valid @RequestBody AssignPermissionRequest req) {
        permissionService.assignPerms(req);
    }
}
