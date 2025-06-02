package com.chp.chpers.service;

import com.chp.chpers.dto.SkillDTO;
import com.chp.chpers.model.PaginatedResponse;

public interface SkillService {
    Integer createSkill(SkillDTO.CreateRequest dto);
    void updateSkill(Integer id, SkillDTO.UpdateRequest dto);
    void deleteSkill(Integer id);
    SkillDTO.Detail getSkillDetail(Integer id);

    // Lấy list có phân trang + sort + search
    PaginatedResponse<SkillDTO.ListItem> listSkills(
            String search,       // tìm theo tên (partial match)
            String sortBy,       // field để sort, ví dụ "name" hoặc "createdAt"
            String sortDir,      // "asc" hoặc "desc"
            int page,            // chỉ số trang, 0-based
            int size             // kích thước trang
    );
}
