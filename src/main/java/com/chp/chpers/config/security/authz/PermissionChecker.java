package com.chp.chpers.config.security.authz;

import com.chp.chpers.common.constant.OpEnum;
import com.chp.chpers.config.security.user.UserDetailsImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component("perm")
@RequiredArgsConstructor
@Slf4j
public class PermissionChecker {

    private final PermissionCacheService cacheService;

    public boolean check(String resource, OpEnum op) {
        log.debug("Checking permission - resource: {}, op: {}", resource, op);
        
        if (resource == null || op == null) {
            log.warn("Permission check failed: resource or operation is null");
            return false;
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            log.warn("Permission check failed: no authenticated user");
            return false;
        }

        try {
            Integer userId = ((UserDetailsImpl) auth.getPrincipal()).getId();
            String want = resource + ":" + op.name();
            boolean hasPermission = cacheService.loadPermissionsForUser(userId).contains(want);
            
            log.debug("User {} {} permission '{}' for resource '{}'", 
                     userId, hasPermission ? "has" : "lacks", op.name(), resource);
            
            return hasPermission;
        } catch (ClassCastException e) {
            log.error("Failed to get user details from authentication principal", e);
            return false;
        }
    }

    /**
     * Method để check permission từ annotation hiện tại trong call stack
     */
    public boolean checkWithAnnotation() {
        // Lấy method hiện tại từ call stack
        StackTraceElement[] stackTrace = Thread.currentThread().getStackTrace();
        
        for (StackTraceElement element : stackTrace) {
            try {
                Class<?> clazz = Class.forName(element.getClassName());
                java.lang.reflect.Method[] methods = clazz.getDeclaredMethods();
                
                for (java.lang.reflect.Method method : methods) {
                    if (method.getName().equals(element.getMethodName())) {
                        CheckPermission annotation = method.getAnnotation(CheckPermission.class);
                        if (annotation != null) {
                            return check(annotation.resource(), annotation.op());
                        }
                    }
                }
            } catch (ClassNotFoundException e) {
                log.debug("Could not load class: {}", element.getClassName());
            }
        }
        
        log.warn("No @CheckPermission annotation found in call stack");
        return false;
    }
}