package com.chp.chpers.config.security.authz.annotations.resources;

import com.chp.chpers.config.security.authz.annotations.PermissionAnnotations;
import org.springframework.security.access.prepost.PreAuthorize;
import java.lang.annotation.*;

/**
 * Permission annotations cho resource DEPARTMENT.
 * Sử dụng: @DepartmentPermissions.CanCreate, @DepartmentPermissions.CanRead, etc.
 */
public class DepartmentPermissions implements PermissionAnnotations {

    private static final String RESOURCE = "DEPARTMENT";

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).CREATE)")
    public @interface CanCreate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public @interface CanRead {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).UPDATE)")
    public @interface CanUpdate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).DELETE)")
    public @interface CanDelete {}
}