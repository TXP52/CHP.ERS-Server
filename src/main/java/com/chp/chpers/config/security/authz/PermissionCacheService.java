package com.chp.chpers.config.security.authz;

import com.chp.chpers.repository.PermissionEntityRepository;
import com.chp.chpers.repository.UserEntityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PermissionCacheService {

    private final PermissionEntityRepository permRepo;
    private final UserEntityRepository userRepo;

    @Cacheable(value = "userPermissions", key = "#userId")
    public Set<String> loadPermissionsForUser(Integer userId) {
        log.info("=== LOADING PERMISSIONS FOR USER {} ===", userId);
        
        Set<String> allPermissions = new HashSet<>();
        
        try {
            // 1. Load permissions từ roles của user
            Set<String> rolePermissions = loadPermissionsFromRoles(userId);
            log.info("Permissions from roles: {}", rolePermissions);
            allPermissions.addAll(rolePermissions);
            
            // 2. Load permissions trực tiếp của user (kiểm tra expiration)
            Set<String> directPermissions = loadDirectPermissionsWithExpiration(userId);
            log.info("Direct permissions (not expired): {}", directPermissions);
            allPermissions.addAll(directPermissions);
            
            log.info("=== FINAL PERMISSIONS FOR USER {}: {} ===", userId, allPermissions);
            return allPermissions;
            
        } catch (Exception e) {
            log.error("❌ Error loading permissions for user {}", userId, e);
            return Set.of();
        }
    }

    /**
     * Load permissions từ tất cả roles của user
     */
    private Set<String> loadPermissionsFromRoles(Integer userId) {
        log.debug("Loading permissions from roles for user {}", userId);
        
        return permRepo.findAllByUserIdThroughRoles(userId).stream()
                .map(p -> {
                    String permStr = p.getResource().getCode() + ":" + p.getOperation().name();
                    log.debug("Role permission: {}", permStr);
                    return permStr;
                })
                .collect(Collectors.toSet());
    }

    /**
     * Load permissions trực tiếp của user và kiểm tra expiration
     */
    private Set<String> loadDirectPermissionsWithExpiration(Integer userId) {
        log.debug("Loading direct permissions for user {}", userId);
        
        return permRepo.findAllDirectByUserId(userId).stream()
                .filter(up -> {
                    // Kiểm tra expiration
                    if (up.getExpiresAt() != null) {
                        boolean isExpired = up.getExpiresAt().isBefore(LocalDateTime.now());
                        if (isExpired) {
                            log.debug("Permission expired: {} expires at {}", 
                                    up.getPermission().getResource().getCode() + ":" + up.getPermission().getOperation().name(),
                                    up.getExpiresAt());
                            return false;
                        }
                    }
                    return true;
                })
                .map(up -> {
                    String permStr = up.getPermission().getResource().getCode() + ":" + up.getPermission().getOperation().name();
                    log.debug("Direct permission: {} (expires: {})", permStr, up.getExpiresAt());
                    return permStr;
                })
                .collect(Collectors.toSet());
    }
}