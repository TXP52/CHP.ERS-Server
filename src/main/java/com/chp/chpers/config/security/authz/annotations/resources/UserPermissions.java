
package com.chp.chpers.config.security.authz.annotations.resources;

import com.chp.chpers.config.security.authz.annotations.PermissionAnnotations;
import org.springframework.security.access.prepost.PreAuthorize;
import java.lang.annotation.*;

/**
 * Permission annotations cho USER resource (user-role và user-permission assignments)
 * Sử dụng: @UserPermissions.CanRead, @UserPermissions.CanAssignRole, etc.
 */
public class UserPermissions implements PermissionAnnotations {

    private static final String RESOURCE = "USER";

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

    // User-specific operations cho role assignments
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).ASSIGN)")
    public @interface CanAssignRole {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).UNASSIGN)")
    public @interface CanUnassignRole {}

    // User-specific operations cho permission assignments
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + RESOURCE + "_PERMISSION', T(com.chp.chpers.common.constant.OpEnum).ASSIGN)")
    public @interface CanAssignPermission {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + RESOURCE + "_PERMISSION', T(com.chp.chpers.common.constant.OpEnum).UNASSIGN)")
    public @interface CanUnassignPermission {}
}