package com.chp.chpers.config.security.authz.annotations.resources;

import org.springframework.security.access.prepost.PreAuthorize;
import java.lang.annotation.*;

/**
 * Permission annotations cho AUDIT_LOG resource
 */
public class AuditLogPermissions {

    private static final String RESOURCE = "AUDIT_LOG";

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public @interface CanRead {}
}