package com.chp.chpers.util;

import com.chp.chpers.entity.UserEntity;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.Builder;
import lombok.Getter;

import java.util.Map;

/**
 * Chứa tất cả dữ liệu ngữ cảnh cần thiết để tạo một thông báo.
 */
@Getter
@Builder
public class NotificationContext {
    private UserEntity actor; // Người gây ra sự kiện
    private UserEntity targetUser; // Người dùng chính trong sự kiện (ví dụ: người được gán vai trò)
    private Map<String, Object> additionalData; // Dữ liệu phụ, ví dụ: RoleEntity, ProjectEntity...
    private JsonNode navigationPayload; // <-- Thêm trường này

}
