package com.chp.chpers.config.security.authz;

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

    @Override
    public boolean hasPermission(Authentication auth, Object targetDomainObject, Object permission) {
        if (auth == null || permission == null) {
            log.debug("Authentication or permission is null");
            return false;
        }

        String permName = permission.toString();
        String email = getUserEmail(auth);

        if (email == null) {
            log.debug("Cannot extract email from authentication");
            return false;
        }

        // Kiểm tra quyền phủ định trước (nếu enabled)
        if (checkUserHasPermission(email, "DENY_" + permName)) {
            log.debug("User {} has denial permission for {}", email, permName);
            return false;
        }

        // Kiểm tra quyền tổng quát
        boolean hasPermission = checkUserHasPermission(email, permName);
        if (!hasPermission) {
            log.debug("Access denied: User {} attempted to access with permission {}", email, permName);
        } else {
            log.debug("Access granted: User {} has permission {}", email, permName);
        }

        return hasPermission;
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

    /**
     * Kiểm tra quyền (không cache - tối ưu với expires_at)
     */
    private boolean checkUserHasPermission(String email, String permName) {
        return userRepo.findByEmailWithRolesAndPermissions(email)
                .map(user -> {
                    // Kiểm tra quyền trực tiếp (có kiểm tra expires_at)
                    boolean hasDirectPermission = user.getUserPermissions().stream()
                            .filter(up -> up.getExpiresAt() == null ||
                                    up.getExpiresAt().isAfter(LocalDateTime.now()))
                            .anyMatch(up -> checkPermissionMatch(up.getPermission(), permName));

                    if (hasDirectPermission) {
                        log.debug("User {} has direct permission {}", email, permName);
                        return true;
                    }

                    // Kiểm tra quyền thông qua vai trò
                    boolean hasRolePermission = user.getRoles().stream()
                            .flatMap(r -> r.getPermissions().stream())
                            .anyMatch(p -> checkPermissionMatch(p, permName));

                    if (hasRolePermission) {
                        log.debug("User {} has permission {} via roles", email, permName);
                    }

                    return hasRolePermission;
                })
                .orElse(false);
    }

    /**
     * Kiểm tra quyền có khớp với quyền yêu cầu không (hỗ trợ hierarchical permissions)
     */
    private boolean checkPermissionMatch(PermissionEntity permission, String requiredPermName) {
        // Kiểm tra trực tiếp
        if (permission.getName().equals(requiredPermName)) {
            return true;
        }

        // Kiểm tra phân cấp quyền nếu có parent (có thể enable sau)
        if (permission.getParentPermission() != null) {
            return checkPermissionMatch(permission.getParentPermission(), requiredPermName);
        }

        return false;
    }

    @Override
    public boolean hasPermission(Authentication auth, Serializable targetId,
                                 String targetType, Object permission) {
        // Có thể mở rộng cho object-level security
        return hasPermission(auth, null, permission);
    }
}