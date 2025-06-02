package com.chp.chpers.service;

import com.chp.chpers.dto.UserSkillDTO;

import java.util.List;

public interface UserSkillService {
    Integer addUserSkill(Integer userId, UserSkillDTO.CreateRequest dto);
    void updateUserSkill(Integer id, UserSkillDTO.UpdateRequest dto);
    void removeUserSkill(Integer id);
    UserSkillDTO.Detail getUserSkillDetail(Integer id);
    UserSkillDTO.ListResponse listUserSkillsByUser(Integer userId);
}
