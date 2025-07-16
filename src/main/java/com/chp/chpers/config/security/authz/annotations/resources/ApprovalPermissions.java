package com.chp.chpers.config.security.authz.annotations.resources;

import org.springframework.security.access.prepost.PreAuthorize;
import java.lang.annotation.*;

/**
 * Permission annotations cho APPROVAL resource
 */
public class ApprovalPermissions {

    private static final String RESOURCE = "APPROVAL";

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
    @PreAuthorize("@perm.check('" + RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).APPROVE)")
    public @interface CanApprove {}
}