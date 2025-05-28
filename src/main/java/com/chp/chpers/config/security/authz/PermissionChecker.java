package com.chp.chpers.config.security.authz;

import com.chp.chpers.common.constant.OpEnum;
import com.chp.chpers.config.security.user.UserDetailsImpl;
import com.chp.chpers.repository.PermissionEntityRepository;
import com.chp.chpers.repository.RoleEntityRepository;
import com.chp.chpers.entity.PermissionEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component("perm")
@RequiredArgsConstructor
public class PermissionChecker {

    private final PermissionEntityRepository permRepo;
    private final RoleEntityRepository roleRepo;

    public boolean check(String resource, OpEnum op) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return false;

        Integer userId = ((UserDetailsImpl) auth.getPrincipal()).getId();

        // 1 – user -> direct permissions
        boolean ok = permRepo.existsByUser(userId, resource, op);
        if (ok) return true;

        // 2 – user -> roles -> permissions
        return roleRepo.existsPermissionOfUserRole(userId, resource, op);
    }
}
