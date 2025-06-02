package com.chp.chpers.service;

import com.chp.chpers.dto.UserSkillDTO;
import com.chp.chpers.model.PaginatedResponse;

public interface UserSkillService {
    Integer addUserSkill(Integer userId, UserSkillDTO.CreateUSRequest dto);
    void updateUserSkill(Integer id, UserSkillDTO.UpdateUSRequest dto);
    void removeUserSkill(Integer id);
    UserSkillDTO.USDetail getUserSkillDetail(Integer id);

    // List có phân trang, filter theo skillName
    PaginatedResponse<UserSkillDTO.USListItem> listUserSkillsByUser(
            Integer userId,
            String search,   // search theo skillName
            String sortBy,
            String sortDir,
            int page,
            int size
    );
}
