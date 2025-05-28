package com.chp.chpers.config.security.authz;

import com.chp.chpers.common.constant.OpEnum;
import com.chp.chpers.config.security.user.UserDetailsImpl;
import com.chp.chpers.entity.PermissionEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.PermissionEntityRepository;
import com.chp.chpers.repository.UserEntityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.PermissionEvaluator;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Component;

import java.io.Serializable;
import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuthzPermissionEvaluator implements PermissionEvaluator {

    private final UserEntityRepository userRepo;
    private final PermissionEntityRepository permissionRepo;
    private final PermissionChecker permChecker;

    @Override
    public boolean hasPermission(Authentication a, Object target, Object op) {
        return permChecker.check(target.toString(), OpEnum.valueOf(op.toString()));
    }


    /**
     * Lấy email từ Authentication object (hỗ trợ cả OAuth2 và form login)
     */
    private String getUserEmail(Authentication auth) {
        Object principal = auth.getPrincipal();

        if (principal instanceof OAuth2User) {
            return ((OAuth2User) principal).getAttribute("email");
        } else if (principal instanceof UserDetailsImpl) {
            return ((UserDetailsImpl) principal).getEmail();
        } else if (principal instanceof String) {
            // Fallback: tìm user theo username
            return userRepo.findByUsername((String) principal)
                    .map(UserEntity::getEmail)
                    .orElse(null);
        }

        log.warn("Unknown principal type: {}", principal.getClass());
        return null;
    }



    @Override
    public boolean hasPermission(Authentication auth, Serializable targetId,
                                 String targetType, Object permission) {
        // Có thể mở rộng cho object-level security
        return hasPermission(auth, null, permission);
    }
}