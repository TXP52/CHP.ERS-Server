package com.chp.chpers.config.security.authz.annotations.resources;

import com.chp.chpers.config.security.authz.annotations.PermissionAnnotations;
import org.springframework.security.access.prepost.PreAuthorize;
import java.lang.annotation.*;

/**
 * Permission annotations cho các resource liên quan đến Project.
 * Bao gồm: PROJECT, PROJECT_CATEGORY, và PROJECT_PARTICIPATION.
 */
public class ProjectPermissions implements PermissionAnnotations {

    // ========== PROJECT ==========
    private static final String PROJECT_RESOURCE = "PROJECT";

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + PROJECT_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).CREATE)")
    public @interface CanCreate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + PROJECT_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public @interface CanRead {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + PROJECT_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).UPDATE)")
    public @interface CanUpdate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + PROJECT_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).DELETE)")
    public @interface CanDelete {}

    // ========== PROJECT_CATEGORY (Danh mục loại dự án) ==========
    private static final String CATEGORY_RESOURCE = "PROJECT_CATEGORY";

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + CATEGORY_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).CREATE)")
    public @interface CanCreateCategory {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + CATEGORY_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public @interface CanReadCategory {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + CATEGORY_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).UPDATE)")
    public @interface CanUpdateCategory {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + CATEGORY_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).DELETE)")
    public @interface CanDeleteCategory {}

    // ========== PROJECT_PARTICIPATION (Kinh nghiệm tham gia dự án) ==========
    private static final String PARTICIPATION_RESOURCE = "PROJECT_PARTICIPATION";

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + PARTICIPATION_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).CREATE)")
    public @interface CanCreateParticipation {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + PARTICIPATION_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public @interface CanReadParticipation {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + PARTICIPATION_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).UPDATE)")
    public @interface CanUpdateParticipation {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + PARTICIPATION_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).DELETE)")
    public @interface CanDeleteParticipation {}
}