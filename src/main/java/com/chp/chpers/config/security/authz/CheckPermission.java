package com.chp.chpers.config.security.authz;


import com.chp.chpers.common.constant.OpEnum;
import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.annotation.*;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@PreAuthorize("@perm.check(#resource, #op)")
public @interface CheckPermission {
    String resource();
    OpEnum op();
}
