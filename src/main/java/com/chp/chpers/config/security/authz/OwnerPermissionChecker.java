// File: src/main/java/com/chp/chpers/config/security/authz/OwnerPermissionChecker.java
package com.chp.chpers.config.security.authz;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.OpEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.util.CommonUtils; // Sử dụng CommonUtils để lấy user ID
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Component này chuyên xử lý các kiểm tra quyền liên quan đến "quyền sở hữu",
 * tức là phân biệt giữa việc người dùng thao tác trên tài nguyên của chính họ
 * và trên tài nguyên của người khác.
 */
@Component("ownerPerm")
@RequiredArgsConstructor
public class OwnerPermissionChecker {

    private final PermissionChecker permChecker;

    /**
     * Kiểm tra quyền CRUD trên hồ sơ của một người dùng.
     *
     * @param targetUserId ID của người dùng mà hành động đang nhắm tới (từ @PathVariable).
     * @param resource     Tên resource (e.g., "USER", "USER_SKILL").
     * @param operation    Hành động (e.g., OpEnum.UPDATE).
     * @return true nếu được phép.
     */
    public boolean checkProfilePermission(Integer targetUserId, String resource, OpEnum operation) {
        Integer currentUserId = CommonUtils.getCurrentUserId();

        // Nếu không thể xác thực người dùng, từ chối ngay lập tức
        if (currentUserId == null) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Không thể xác thực người dùng.");
        }

        if (currentUserId.equals(targetUserId)) {
            return true;
        }

        // 2. Nếu không, kiểm tra xem người dùng có quyền chung (admin/manager) hay không
        //    Hàm permChecker.check sẽ tự động ném exception nếu không có quyền.
        return permChecker.check(resource, operation);
    }
}