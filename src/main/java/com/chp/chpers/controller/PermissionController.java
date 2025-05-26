package com.chp.chpers.controller;

import com.chp.chpers.dto.authz.PermissionRequest;
import com.chp.chpers.dto.authz.PermissionResponse;
import com.chp.chpers.entity.PermissionEntity;
import com.chp.chpers.service.AuthzService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/authz/permissions")
@RequiredArgsConstructor
public class PermissionController {

    private final AuthzService permissionService;

    /* ---------- CREATE ---------- */
    @PostMapping
    @PreAuthorize("hasPermission(null,'ACL_PERMISSION_CREATE')")
    public ResponseEntity<PermissionResponse> create(
            @Valid @RequestBody PermissionRequest req) {

        PermissionEntity p = permissionService.createPerm(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(toDto(p));
    }

    /* ---------- UPDATE ---------- */
    @PutMapping("/{id}")
    @PreAuthorize("hasPermission(null,'ACL_PERMISSION_UPDATE')")
    public PermissionResponse update(@PathVariable Integer id,
                                     @Valid @RequestBody PermissionRequest req) {
        return toDto(permissionService.updatePerm(id, req));
    }

    /* ---------- DELETE ---------- */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasPermission(null,'ACL_PERMISSION_DELETE')")
    public void delete(@PathVariable Integer id) {
        permissionService.deletePerm(id);
    }

    /* ---------- Helper ---------- */
    private PermissionResponse toDto(PermissionEntity p) {
        return new PermissionResponse(
                p.getId(), p.getName(), p.getDescription(), p.getGroupName());
    }
}
