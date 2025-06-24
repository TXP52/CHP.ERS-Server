package com.chp.chpers.service;

import com.chp.chpers.dto.AuditDTO.*;
import com.chp.chpers.dto.AuthzDTO;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public interface AuditService {
    /**
     * Lấy lịch sử thay đổi của một user (audit user-role)
     */
    List<UserRoleLogDto> getUserRoleLogs(Integer userId);

    /**
     * Lấy toàn bộ lịch sử user-role (nếu không truyền userId) hoặc có thể dùng riêng method khác
     */
    List<UserRoleLogDto> getAllUserRoleLogs();

    /**
     * Lấy lịch sử thay đổi permissions cho một role (audit role-permission)
     */
    List<RolePermissionLogDto> getRolePermissionLogs(Integer roleId);

    /**
     * Lấy toàn bộ lịch sử role-permission
     */
    List<RolePermissionLogDto> getAllRolePermissionLogs();

    List<AuthzDTO.PermissionForUserDto> getResourcesByUser(Integer userId);

    JsonNode getHistoryforUserInfo(Integer userId);

    JsonNode getHistoryForEmployeeContract(Integer contractId);

    JsonNode getDepartmentHistory(Integer id);

    JsonNode getCompanyHistory(Integer id);

    JsonNode getRoleLog(Integer id);


    JsonNode getSkillHistory(Integer skillId);

    /**
     * Lấy lịch sử thay đổi của UserSkill (history JSON)
     */
    JsonNode getUserSkillHistory(Integer userSkillId);

    /**
     * Lấy lịch sử thay đổi của Certificate (history JSON)
     */
    JsonNode getCertificateHistory(Integer certificateId);

    JsonNode getWorkExperienceHistory(Integer workExperienceId);

    /**
     * Lấy lịch sử thay đổi của ProjectParticipation (history JSON)
     */
    JsonNode getProjectParticipationHistory(Integer projectParticipationId);

    /**
     * Lấy lịch sử thay đổi của Project (history JSON)
     */
    JsonNode getProjectHistory(Integer projectId);
    // --- END ADDED METHODS ---

    /**
     * Lấy lịch sử thay đổi của Task (history JSON)
     */
    JsonNode getTaskHistory(Integer taskId);

}
