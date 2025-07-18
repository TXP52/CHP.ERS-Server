package com.chp.chpers.config.approval;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequiresApproval {
    /**
     * Mã của resource cần quyền phê duyệt.
     * Phải khớp với 'code' trong bảng ResourceEntity. Ví dụ: "DEPARTMENT", "PROJECT".
     */
    String resourceCode();

    /**
     * Template để tạo mô tả cho yêu cầu.
     * Ví dụ: "Yêu cầu tạo phòng ban mới: {{name}}"
     */
    String descriptionTemplate();

    /**
     * Tên của phương thức nghiệp vụ sẽ được gọi sau khi phê duyệt.
     * Ví dụ: "createCompany", "createDepartment"
     */
    String targetMethodName();
}