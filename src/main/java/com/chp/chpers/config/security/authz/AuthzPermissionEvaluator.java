package com.chp.chpers.config.security.authz;

import com.chp.chpers.entity.PermissionEntity;
import com.chp.chpers.repository.PermissionEntityRepository;
import com.chp.chpers.repository.UserEntityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.access.PermissionEvaluator;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Component;

import java.io.Serializable;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuthzPermissionEvaluator implements PermissionEvaluator {

    private final UserEntityRepository userRepo;
    private final PermissionEntityRepository permissionRepo;

    @Cacheable(value = "userPermissionsCache", key = "#auth.name + '-' + #permission")
    @Override
    public boolean hasPermission(Authentication auth,
                                 Object targetDomainObject,
                                 Object permission) {
        if (auth == null || permission == null) {
            log.debug("Authentication or permission is null");
            return false;
        }

        String permName = permission.toString();
        OAuth2User principal = (OAuth2User) auth.getPrincipal();
        String email = principal.getAttribute("email");

        // Kiểm tra quyền phủ định (nếu cần)
        if (checkUserHasPermission(email, "DENY_" + permName)) {
            log.debug("User {} has denial permission for {}", email, permName);
            return false;
        }

        // Kiểm tra quyền tổng quát
        boolean hasPermission = checkUserHasPermission(email, permName);
        if (!hasPermission) {
            log.debug("Access denied: User {} attempted to access with permission {}", email, permName);
        }

        return hasPermission;
    }

    /**
     * Kiểm tra nếu người dùng có quyền cụ thể, có xét đến phân cấp quyền
     */
    private boolean checkUserHasPermission(String email, String permName) {
        return userRepo.findByEmail(email)
                .map(user -> {
                    // Kiểm tra quyền trực tiếp
                    boolean hasDirectPermission = user.getUserPermissions().stream()
                            .anyMatch(up -> checkPermissionMatch(up.getPermission(), permName));

                    if (hasDirectPermission) return true;

                    // Kiểm tra quyền thông qua vai trò
                    return user.getRoles().stream()
                            .flatMap(r -> r.getPermissions().stream())
                            .anyMatch(p -> checkPermissionMatch(p, permName));
                })
                .orElse(false);
    }

    /**
     * Kiểm tra quyền có khớp với quyền yêu cầu không, có xét đến phân cấp quyền
     */
    private boolean checkPermissionMatch(PermissionEntity permission, String requiredPermName) {
        // Kiểm tra trực tiếp
        if (permission.getName().equals(requiredPermName)) return true;

//        // Kiểm tra phân cấp quyền nếu có parent
//        if (permission.getParent() != null) {
//            return checkPermissionMatch(permission.getParent(), requiredPermName);
//        }

        return false;
    }

    @Override
    public boolean hasPermission(Authentication auth, Serializable targetId,
                                 String targetType, Object permission) {
        // Phương thức đơn giản hơn cho trường hợp đối tượng có ID
        if (auth == null || permission == null) return false;

        // Kiểm tra quyền chung
        return hasPermission(auth, null, permission);
    }

    /**
     * Xóa cache quyền cho người dùng cụ thể
     */
    @CacheEvict(value = "userPermissionsCache", key = "#userEmail + '-*'")
    public void clearPermissionCacheForUser(String userEmail) {
        log.debug("Cleared permission cache for user: {}", userEmail);
    }

    /**
     * Xóa toàn bộ cache quyền
     */
    @CacheEvict(value = "userPermissionsCache", allEntries = true)
    public void clearAllPermissionCache() {
        log.debug("Cleared all permission cache");
    }
}