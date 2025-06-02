package com.chp.chpers.service;

import com.chp.chpers.dto.UserSkillDTO;
import com.chp.chpers.model.PaginatedResponse;

public interface UserSkillService {
    Integer addUserSkill(Integer userId, UserSkillDTO.CreateRequest dto);
    void updateUserSkill(Integer id, UserSkillDTO.UpdateRequest dto);
    void removeUserSkill(Integer id);
    UserSkillDTO.Detail getUserSkillDetail(Integer id);

    // List có phân trang, filter theo skillName
    PaginatedResponse<UserSkillDTO.ListItem> listUserSkillsByUser(
            Integer userId,
            String search,   // search theo skillName
            String sortBy,
            String sortDir,
            int page,
            int size
    );
}
