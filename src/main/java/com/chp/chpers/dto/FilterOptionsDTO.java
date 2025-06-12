// File: com/chp/chpers/dto/FilterOptionsDTO.java (Tạo file mới)
package com.chp.chpers.dto;

import java.util.List;

public class FilterOptionsDTO {

    /**
     * Một record chung cho các tùy chọn trong dropdown/multiselect.
     * @param id Mã định danh để gửi về cho API lọc.
     * @param name Tên để hiển thị cho người dùng.
     */
    public record OptionItem<T>(T id, String name) {}

    /**
     * DTO chứa tất cả các danh sách tùy chọn cho bộ lọc nhân sự.
     */
    public record FilterOptionsResponse(
            // Tiêu chí Bằng cấp & Chứng chỉ
            List<String> allMajors, // Chuyên ngành là text tự do, không có ID
            List<String> allRanks,  // Hạng cũng là text, không có ID

            // Tiêu chí Kinh nghiệm
            List<OptionItem<String>> allProjectRoles,       // Vai trò trong dự án là text
            List<OptionItem<String>> allProjectTypes,       // Loại dự án là text
            List<OptionItem<Integer>> allConstructionLevels,// Cấp công trình là số
            List<OptionItem<Integer>> allCompanies,          // Công ty (CompanyCategory)

            // Tiêu chí Năng lực
            List<OptionItem<Integer>> allSkills,             // Kỹ năng
            List<OptionItem<Integer>> allTags                // Tags của chứng chỉ
    ) {}
}