package com.chp.chpers.common.event.cache;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Sự kiện được phát ra khi danh sách quyền (permissions) của một vai trò (Role) thay đổi.
 * Mục đích chính là để kích hoạt các hành động phụ, chẳng hạn như xóa cache quyền của
 * tất cả người dùng thuộc vai trò đó.
 */
@Getter
public class RolePermissionsChangedEvent extends ApplicationEvent {

    private final Integer roleId;

    /**
     * @param source  Đối tượng nguồn phát ra sự kiện (thường là 'this' từ service).
     * @param roleId  ID của vai trò có quyền vừa bị thay đổi.
     */
    public RolePermissionsChangedEvent(Object source, Integer roleId) {
        super(source);
        this.roleId = roleId;
    }
}