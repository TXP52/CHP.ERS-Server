package com.chp.chpers.dto;

import java.io.Serializable;
import java.util.Set;

/**
 * Đối tượng chứa ngữ cảnh của người dùng, được cache lại để tăng tốc độ truy vấn
 * và kiểm tra quyền.
 * Implement Serializable để tương thích với Redis.
 */
public record UserContextDTO(
        Integer userId,
        String username,
        Integer departmentId,
        Set<Integer> companyIds, // Một người có thể có hợp đồng với nhiều công ty
        Set<Integer> projectIds, // Các dự án người đó tham gia
        Set<String> roles        // Tên các vai trò
) implements Serializable {
}