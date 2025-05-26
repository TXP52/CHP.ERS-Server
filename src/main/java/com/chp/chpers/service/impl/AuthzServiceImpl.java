package com.chp.chpers.service.impl;


import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.authz.AssignPermissionRequest;
import com.chp.chpers.dto.authz.AssignRoleRequest;
import com.chp.chpers.dto.authz.PermissionRequest;
import com.chp.chpers.dto.authz.RoleRequest;
import com.chp.chpers.entity.*;
import com.chp.chpers.repository.PermissionEntityRepository;
import com.chp.chpers.repository.RoleEntityRepository;
import com.chp.chpers.repository.UserEntityRepository;
import com.chp.chpers.service.AuthzService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthzServiceImpl implements AuthzService {

    private final RoleEntityRepository roleRepo;
    private final PermissionEntityRepository permRepo;
    private final UserEntityRepository userRepo;

    /* ---------- Permission ---------- */
    public PermissionEntity createPerm(PermissionRequest r){
        permRepo.findByName(r.name()).ifPresent(p ->
        { throw new APIException(ErrorEnum.PERMISSION_EXIST); });

        PermissionEntity p = new PermissionEntity();
        p.setName(r.name().trim().toUpperCase());
        p.setDescription(r.description());
        p.setGroupName(r.groupName());
        p.setCreatedAt(LocalDateTime.now());
        p.setIsDeleted(false);
        return permRepo.save(p);
    }

    public PermissionEntity updatePerm(Integer id, PermissionRequest r){
        PermissionEntity p = permRepo.findById(id).orElseThrow(() ->
                new APIException(ErrorEnum.NOT_FOUND,"Permission"));
        p.setName(r.name().trim().toUpperCase());
        p.setDescription(r.description());
        p.setGroupName(r.groupName());
        p.setUpdatedAt(LocalDateTime.now());
        return p;
    }

    public void deletePerm(Integer id){ permRepo.deleteById(id); }

    /* ---------- Role ---------- */
    public RoleEntity createRole(RoleRequest r){
        roleRepo.findByName(r.name()).ifPresent(role ->
        { throw new APIException(ErrorEnum.ROLE_EXIST); });

        RoleEntity role = new RoleEntity();
        role.setName(r.name().trim().toUpperCase());
        role.setCreatedAt(LocalDateTime.now());
        role.setIsDeleted(false);
        return roleRepo.save(role);
    }

    public RoleEntity updateRole(Integer id, RoleRequest r){
        RoleEntity role = roleRepo.findById(id).orElseThrow(() ->
                new APIException(ErrorEnum.NOT_FOUND,"Role"));
        role.setName(r.name().trim().toUpperCase());
        role.setUpdatedAt(LocalDateTime.now());
        return role;
    }

    public void addPermsToRole(Integer roleId, List<Integer> permIds){
        RoleEntity role = roleRepo.findById(roleId).orElseThrow(() ->
                new APIException(ErrorEnum.NOT_FOUND,"Role"));
        List<PermissionEntity> perms = permRepo.findAllById(permIds);
        role.getPermissions().addAll(perms);
    }

    public void deleteRole(Integer id){ roleRepo.deleteById(id); }

    /* ---------- User mapping ---------- */
    public void assignRoles(AssignRoleRequest req){
        UserEntity u = userRepo.findById(Long.valueOf(req.userId())).orElseThrow(() ->
                new APIException(ErrorEnum.NOT_FOUND,"User"));
        u.setRoles(new HashSet<>(roleRepo.findAllById(req.roleIds())));
    }

    public void assignPerms(AssignPermissionRequest req){
        UserEntity u = userRepo.findById(Long.valueOf(req.userId())).orElseThrow(() ->
                new APIException(ErrorEnum.NOT_FOUND,"User"));
        u.getUserPermissions().clear();
        permRepo.findAllById(req.permissionIds())
                .forEach(p -> u.getUserPermissions()
                        .add(new UserPermissionEntity(null,u,p,null)));
    }
}
