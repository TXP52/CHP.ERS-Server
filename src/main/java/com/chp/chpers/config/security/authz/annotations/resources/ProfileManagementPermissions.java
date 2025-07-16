package com.chp.chpers.config.security.authz.annotations.resources;

import com.chp.chpers.config.security.authz.annotations.PermissionAnnotations;
import org.springframework.security.access.prepost.PreAuthorize;
import java.lang.annotation.*;

/**
 * Lớp này gom nhóm các annotation phân quyền cho các resource liên quan đến
 * quản lý Hồ sơ năng lực cá nhân, bao gồm Kỹ năng, Chứng chỉ, và Kinh nghiệm.
 * Sử dụng: @ProfileManagementPermissions.CanCreateSkill, @ProfileManagementPermissions.CanReadCertificate, etc.
 */
public class ProfileManagementPermissions implements PermissionAnnotations {

    // ========== SKILL (Danh mục Kỹ năng chung) ==========
    private static final String SKILL_RESOURCE = "SKILL";

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + SKILL_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).CREATE)")
    public @interface CanCreateSkill {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + SKILL_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public @interface CanReadSkill {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + SKILL_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).UPDATE)")
    public @interface CanUpdateSkill {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + SKILL_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).DELETE)")
    public @interface CanDeleteSkill {}

    // ========== USER_SKILL (Kỹ năng của từng nhân viên) ==========
    private static final String USER_SKILL_RESOURCE = "USER_SKILL";

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + USER_SKILL_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).CREATE)")
    public @interface CanCreateUserSkill {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + USER_SKILL_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public @interface CanReadUserSkill {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + USER_SKILL_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).UPDATE)")
    public @interface CanUpdateUserSkill {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + USER_SKILL_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).DELETE)")
    public @interface CanDeleteUserSkill {}

    // ========== CERTIFICATE (Chứng chỉ, bằng cấp) ==========
    private static final String CERTIFICATE_RESOURCE = "CERTIFICATE";

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + CERTIFICATE_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).CREATE)")
    public @interface CanCreateCertificate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + CERTIFICATE_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public @interface CanReadCertificate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + CERTIFICATE_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).UPDATE)")
    public @interface CanUpdateCertificate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + CERTIFICATE_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).DELETE)")
    public @interface CanDeleteCertificate {}

    // ========== WORK_EXPERIENCE (Kinh nghiệm làm việc) ==========
    private static final String WORK_EXPERIENCE_RESOURCE = "WORK_EXPERIENCE";

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + WORK_EXPERIENCE_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).CREATE)")
    public @interface CanCreateWorkExperience {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + WORK_EXPERIENCE_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public @interface CanReadWorkExperience {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + WORK_EXPERIENCE_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).UPDATE)")
    public @interface CanUpdateWorkExperience {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + WORK_EXPERIENCE_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).DELETE)")
    public @interface CanDeleteWorkExperience {}


    // ========== PROJECT_PARTICIPATION (Kinh nghiệm dự án) ==========
    private static final String PROJECT_PARTICIPATION_RESOURCE = "PROJECT_PARTICIPATION";

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + PROJECT_PARTICIPATION_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).CREATE)")
    public @interface CanCreateProjectParticipation {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + PROJECT_PARTICIPATION_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public @interface CanReadProjectParticipation {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + PROJECT_PARTICIPATION_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).UPDATE)")
    public @interface CanUpdateProjectParticipation {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + PROJECT_PARTICIPATION_RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).DELETE)")
    public @interface CanDeleteProjectParticipation {}
}