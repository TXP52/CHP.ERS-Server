package com.chp.chpers.service;

import com.chp.chpers.dto.SkillDTO;
import com.chp.chpers.model.PaginatedResponse;

public interface SkillService {
    Integer createSkill(SkillDTO.CreateSkillRequest dto);
    void updateSkill(Integer id, SkillDTO.UpdateSkillRequest dto);
    void deleteSkill(Integer id);
    SkillDTO.SkillDetail getSkillDetail(Integer id);

    // Lấy list có phân trang + sort + search
    PaginatedResponse<SkillDTO.SkillListItem> listSkills(
            String search,       // tìm theo tên (partial match)
            String sortBy,       // field để sort, ví dụ "name" hoặc "createdAt"
            String sortDir,      // "asc" hoặc "desc"
            int page,            // chỉ số trang, 0-based
            int size             // kích thước trang
    );
}
