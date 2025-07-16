package com.chp.chpers.config.security.authz.annotations.resources;

import org.springframework.security.access.prepost.PreAuthorize;
import java.lang.annotation.*;

/**
 * Permission annotations cho DEAD_LETTER_QUEUE resource
 */
public class DeadLetterQueuePermissions {

    private static final String RESOURCE = "DEAD_LETTER_QUEUE";

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public @interface CanRead {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @PreAuthorize("@perm.check('" + RESOURCE + "', T(com.chp.chpers.common.constant.OpEnum).UPDATE)") // Retry is an update-like operation
    public @interface CanUpdate {}
}