package com.chp.chpers.config.security.authz.annotations.resources;

import com.chp.chpers.config.security.authz.annotations.PermissionAnnotations;
import org.springframework.security.access.prepost.PreAuthorize;
import java.lang.annotation.*;

/**
 * Permission annotations cho các resource liên quan đến Notification.
 */
public class NotificationPermissions implements PermissionAnnotations {

    // ========== NOTIFICATION (Quản lý thông báo đã gửi) ==========
    private static final String NOTIFICATION_RESOURCE = "NOTIFICATION";

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + NOTIFICATION_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).CREATE)")
    public @interface CanCreate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + NOTIFICATION_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public @interface CanRead {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + NOTIFICATION_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).UPDATE)")
    public @interface CanUpdate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + NOTIFICATION_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).DELETE)")
    public @interface CanDelete {}

    // ========== NOTIFICATION_TEMPLATE (Quản lý mẫu thông báo) ==========
    private static final String TEMPLATE_RESOURCE = "NOTIFICATION_TEMPLATE";

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + TEMPLATE_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).CREATE)")
    public @interface CanCreateTemplate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + TEMPLATE_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public @interface CanReadTemplate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + TEMPLATE_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).UPDATE)")
    public @interface CanUpdateTemplate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + TEMPLATE_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).DELETE)")
    public @interface CanDeleteTemplate {}
}