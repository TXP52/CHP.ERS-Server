package com.chp.chpers.config.security.authz;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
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

        Set<String> allPermissions = new HashSet<>();
        
        try {
            // 1. Load permissions từ roles của user
            Set<String> rolePermissions = loadPermissions(userId);
            allPermissions.addAll(rolePermissions);
            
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


}