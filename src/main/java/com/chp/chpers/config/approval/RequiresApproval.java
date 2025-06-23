package com.chp.chpers.config.approval;

import java.lang.annotation.*;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequiresApproval {
    String requestType();
    String descriptionTemplate();
    String approverStrategy();
}