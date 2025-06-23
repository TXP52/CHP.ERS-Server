// File: src/main/java/com/chp/chpers/service/approval/SystemAdministratorApproverResolver.java
package com.chp.chpers.service.approval;

import com.chp.chpers.entity.RoleEntity;
import com.chp.chpers.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Chiến lược tìm người duyệt: Gán yêu cầu cho nhóm có vai trò quản trị hệ thống.
 * Phù hợp cho các yêu cầu thay đổi cấu hình cấp cao như tạo phòng ban mới.
 */
@Component("systemAdministratorApprover") // Tên bean mới
@RequiredArgsConstructor
public class SystemAdministratorApproverResolver implements ApproverResolver {

    // Giả sử vai trò quản trị cấp cao nhất trong hệ thống của bạn có tên là "SYSTEM_ADMIN"
    // Nếu tên khác, bạn có thể thay đổi ở đây.
    private static final String ADMIN_ROLE_NAME = "ADMIN";

    private final RoleRepository roleRepository;

    /**
     * Tìm và trả về đối tượng phân công dựa trên vai trò quản trị hệ thống.
     * @param payloadDto DTO của yêu cầu gốc (không được sử dụng trong chiến lược này).
     * @return Một đối tượng ApprovalAssignment trỏ đến ID của vai trò quản trị.
     */
    @Override
    public ApprovalAssignment resolve(Object payloadDto) {
        RoleEntity adminRole = roleRepository.findByName(ADMIN_ROLE_NAME)
                .orElseThrow(() -> new IllegalStateException("Hệ thống chưa có vai trò '" + ADMIN_ROLE_NAME + "'. Vui lòng tạo trước."));

        // Trả về một đối tượng phân công dựa trên ROLE_ID
        return new ApprovalAssignment(null, adminRole.getId());
    }

    /**
     * Trả về tên định danh của bean này.
     * @return Tên của chiến lược.
     */
    @Override
    public String getStrategyName() {
        return "systemAdministratorApprover";
    }
}
