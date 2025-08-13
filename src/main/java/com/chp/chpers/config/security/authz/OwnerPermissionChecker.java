// chp-cdc/chp-ers.server/CHP-CDC-CHP-ERS.Server-61e32690e6db178f1106ffb36679886be5e3096e/src/main/java/com/chp/chpers/config/security/authz/OwnerPermissionChecker.java
package com.chp.chpers.config.security.authz;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.OpEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.entity.UserEntity; // Thêm import
import com.chp.chpers.util.CommonUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j; // Thêm import
import org.springframework.stereotype.Component;

@Component("ownerPerm")
@RequiredArgsConstructor
@Slf4j // Thêm annotation
public class OwnerPermissionChecker {

    private final PermissionChecker permChecker;

    public boolean checkProfilePermission(Integer targetUserId, String resource, OpEnum operation) {
        Integer currentUserId = CommonUtils.getCurrentUserId();

        if (currentUserId == null) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Không thể xác thực người dùng.");
        }

        if (currentUserId.equals(targetUserId)) {
            return true;
        }

        return permChecker.check(resource, operation);
    }

    /**
     * Kiểm tra xem người dùng hiện tại có quyền tự động xác minh (bypass)
     * cho một tài nguyên thuộc về người dùng mục tiêu hay không.
     *
     * @param targetUser Người dùng sở hữu tài nguyên.
     * @param resourceCode Tên của resource (e.g., "WORK_EXPERIENCE", "CERTIFICATE").
     * @return true nếu được phép bypass, ngược lại false.
     */
    public boolean canAutoVerify(UserEntity targetUser, String resourceCode) {
        Integer currentUserId = CommonUtils.getCurrentUserId();
        if (currentUserId == null) {
            return false;
        }

        // 1. Người dùng không thể tự xác minh cho chính mình.
//        if (currentUserId.equals(targetUser.getId())) {
//            return false;
//        }

        // 2. Kiểm tra quyền APPROVE chung (dành cho Admin/HR).
        try {
            if (permChecker.check(resourceCode, OpEnum.APPROVE)) {
                log.info("Bypass verification: User {} has general {}:APPROVE permission.", currentUserId, resourceCode);
                return true;
            }
        } catch (APIException e) {
        }

        // 3. Kiểm tra xem người dùng hiện tại có phải là Trưởng phòng của người dùng mục tiêu không.
        // Logic này chỉ áp dụng cho các resource do Trưởng phòng quản lý.
        // Đối với "USER", người duyệt là HR nên sẽ không rơi vào trường hợp này.
        if (targetUser.getDepartment() != null && targetUser.getDepartment().getDepartmentHead() != null) {
            if (currentUserId.equals(targetUser.getDepartment().getDepartmentHead().getId())) {
                log.info("Bypass verification: User {} is the Department Head of target user {}.", currentUserId, targetUser.getId());
                return true;
            }
        }

        return false;
    }
}