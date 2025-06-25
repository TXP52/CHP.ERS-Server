package com.chp.chpers.config.cache;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.repository.PermissionRepository;
import com.chp.chpers.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PermissionCacheService {

    private final PermissionRepository permRepo;
    private final UserRepository userRepo;

    @Cacheable(value = "userPermissions", key = "#userId")
    public Set<String> loadPermissionsForUser(Integer userId) {

        Set<String> allPermissions = new HashSet<>();
        
        try {
            // 1. Load permissions từ roles của user
            Set<String> permissions = loadPermissions(userId);
            allPermissions.addAll(permissions);
            
            return allPermissions;
            
        } catch (Exception e) {
           throw new  APIException(ErrorEnum.ACCESS_DENIED);
        }
    }

    /**
     * Load permissions từ tất cả roles của user
     */
    private Set<String> loadPermissions(Integer userId) {
        log.debug("Loading permissions from roles for user {}", userId);
        
        return permRepo.findAllEffectivePermissionsByUserId(userId).stream()
                .map(p -> {
                    String permStr = p.getResource().getCode() + ":" + p.getOperation().name();
                    log.debug("Role permission: {}", permStr);
                    return permStr;
                })
                .collect(Collectors.toSet());
    }

    @CacheEvict(value = "userPermissions", key = "#userId")
    public void clearPermissionsForUser(Integer userId) {
        log.info("Evicting permissions cache for user ID: {}", userId);
    }


}