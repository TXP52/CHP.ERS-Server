package com.chp.chpers.controller;

import com.chp.chpers.dto.authz.RoleRequest;
import com.chp.chpers.dto.authz.RoleResponse;
import com.chp.chpers.entity.PermissionEntity;
import com.chp.chpers.entity.RoleEntity;
import com.chp.chpers.service.AuthzService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/authz/roles")
@RequiredArgsConstructor
public class RoleController {

    private final AuthzService permissionService;

    /* ---------- CREATE ---------- */
    @PostMapping
    @PreAuthorize("hasPermission(null,'ACL_ROLE_CREATE')")
    public ResponseEntity<RoleResponse> create(@Valid @RequestBody RoleRequest req) {
        RoleEntity role = permissionService.createRole(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(toDto(role));
    }

    /* ---------- UPDATE ---------- */
    @PutMapping("/{id}")
    @PreAuthorize("hasPermission(null,'ACL_ROLE_UPDATE')")
    public RoleResponse update(@PathVariable Integer id,
                               @Valid @RequestBody RoleRequest req) {
        return toDto(permissionService.updateRole(id, req));
    }

    /* ---------- DELETE ---------- */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasPermission(null,'ACL_ROLE_DELETE')")
    public void delete(@PathVariable Integer id) {
        permissionService.deleteRole(id);
    }

    /* ---------- ADD PERMISSIONS TO ROLE ---------- */
    @PostMapping("/{id}/permissions")
    @PreAuthorize("hasPermission(null,'ACL_ROLE_MANAGE')")
    public void addPermissions(@PathVariable Integer id,
                               @RequestBody List<Integer> permissionIds) {
        permissionService.addPermsToRole(id, permissionIds);
    }

    /* ---------- Helper ---------- */
    private RoleResponse toDto(RoleEntity r) {
        List<String> permNames = r.getPermissions()
                .stream()
                .map(PermissionEntity::getName)
                .toList();
        return new RoleResponse(r.getId(), r.getName(), permNames);
    }
}
