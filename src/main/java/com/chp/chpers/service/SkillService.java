package com.chp.chpers.service;

import com.chp.chpers.dto.SkillDTO;

import java.util.List;

public interface SkillService {
    Integer createSkill(SkillDTO.CreateRequest dto);
    void updateSkill(Integer id, SkillDTO.UpdateRequest dto);
    void deleteSkill(Integer id);
    SkillDTO.Detail getSkillDetail(Integer id);
    SkillDTO.ListResponse listSkills();
}
