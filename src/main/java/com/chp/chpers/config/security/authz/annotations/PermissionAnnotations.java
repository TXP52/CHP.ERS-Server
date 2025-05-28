package com.chp.chpers.config.security.authz.annotations;

import org.springframework.security.access.prepost.PreAuthorize;
import java.lang.annotation.*;

/**
 * Base interface cho tất cả permission annotations
 * Chứa common patterns và utilities
 */
public interface PermissionAnnotations {

    // Common annotation cho bypass admin
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("hasRole('ADMIN')")
    @interface AdminOnly {}

    // Common annotation cho public access
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("permitAll()")
    @interface PublicAccess {}

    // Template cho building expressions
    String PERM_CHECK_TEMPLATE = "@perm.check('%s', T(com.chp.chpers.common.constant.OpEnum).%s)";
}