package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.AuditDTO.UserRoleLogDto;
import com.chp.chpers.dto.AuditDTO.RolePermissionLogDto;
import com.chp.chpers.dto.AuthzDTO;
import com.chp.chpers.service.AuditService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/logs")
@RequiredArgsConstructor
@Tag(name = "Audit", description = "API lấy lịch sử thay đổi")
public class AuditController {

    private final AuditService auditService;

    @GetMapping("/role/{id}")
    @Operation(summary = "Lấy lịch sử thay đổi của Role")
    public ResponseEntity<APIResponse<JsonNode>> getRoleLog(@PathVariable Integer id) {
        JsonNode history = auditService.getRoleLog(id);
        return APIResponse.build(history);
    }

    @GetMapping("/user-roles")
    @Operation(summary = "Lấy toàn bộ lịch sử gán/gỡ Role của Users")
    public ResponseEntity<APIResponse<List<UserRoleLogDto>>> getAllUserRoleLogs() {
        List<UserRoleLogDto> logs = auditService.getAllUserRoleLogs();
        return APIResponse.build(logs);
    }

    @GetMapping("/user-roles/{userId}")
    @Operation(summary = "Lấy lịch sử gán/gỡ Role của một User cụ thể")
    public ResponseEntity<APIResponse<List<UserRoleLogDto>>> getUserRoleLogs(
            @PathVariable Integer userId) {
        List<UserRoleLogDto> logs = auditService.getUserRoleLogs(userId);
        return APIResponse.build(logs);
    }

    @GetMapping("/role-permissions")
    @Operation(summary = "Lấy toàn bộ lịch sử gán/gỡ Permission của Roles")
    public ResponseEntity<APIResponse<List<RolePermissionLogDto>>> getAllRolePermissionLogs() {
        List<RolePermissionLogDto> logs = auditService.getAllRolePermissionLogs();
        return APIResponse.build(logs);
    }

    @GetMapping("/role-permissions/{roleId}")
    @Operation(summary = "Lấy lịch sử gán/gỡ Permission của một Role cụ thể")
    public ResponseEntity<APIResponse<List<RolePermissionLogDto>>> getRolePermissionLogs(
            @PathVariable Integer roleId) {
        List<RolePermissionLogDto> logs = auditService.getRolePermissionLogs(roleId);
        return APIResponse.build(logs);
    }

    @GetMapping("/users/{userId}/direct-permissions")
    @Operation(summary = "Lấy danh sách quyền trực tiếp (direct permissions) của một user")
    public ResponseEntity<APIResponse<List<AuthzDTO.PermissionForUserDto>>> getDirectPermissionsOfUser(
            @PathVariable Integer userId) {
        List<AuthzDTO.PermissionForUserDto> perms = auditService.getResourcesByUser(userId);
        return APIResponse.build(perms);
    }

    @GetMapping("/usersInfo/{userId}")
    @Operation(summary = "Lấy lịch sử thay đổi thông tin cá nhân")
    public ResponseEntity<APIResponse<JsonNode>> getUserInfoHistory(
            @PathVariable Integer userId) {

        JsonNode history = auditService.getHistoryforUserInfo(userId);
        if (history == null) {
            history = CommonUtils.MAPPER.createObjectNode();
        }

        return APIResponse.build(history);
    }

    @GetMapping("/contracts/{contractId}")
    @Operation(summary = "Lấy lịch sử thay đổi hợp đồng của nhân viên")
    public ResponseEntity<APIResponse<JsonNode>> getContractHistory(
            @PathVariable Integer contractId) {

        JsonNode history = auditService.getHistoryForEmployeeContract(contractId);
        if (history == null) {
            history = CommonUtils.MAPPER.createObjectNode();
        }

        return APIResponse.build(history);
    }

    @GetMapping("/departments/{id}")
    @Operation(summary = "Lấy lịch sử thay đổi của phòng ban")
    public ResponseEntity<APIResponse<JsonNode>> getDepartmentHistory(@PathVariable Integer id) {
        JsonNode history = auditService.getDepartmentHistory(id);
        return APIResponse.build(history);
    }

    @GetMapping("/companies/{id}")
    @Operation(summary = "Lấy lịch sử thay đổi của công ty")
    public ResponseEntity<APIResponse<JsonNode>> getCompanyHistory(@PathVariable Integer id) {
        JsonNode history = auditService.getCompanyHistory(id);
        return APIResponse.build(history);
    }

    @GetMapping("/work-experiences/{workExperienceId}/history")
    @Operation(summary = "Lấy lịch sử thay đổi của một Kinh nghiệm làm việc")
    public ResponseEntity<APIResponse<JsonNode>> getWorkExperienceHistory(
            @PathVariable Integer workExperienceId) {
        JsonNode history = auditService.getWorkExperienceHistory(workExperienceId);
        return APIResponse.build(history); //
    }

    @GetMapping("/project-participations/{projectParticipationId}/history")
    @Operation(summary = "Lấy lịch sử thay đổi của một Kinh nghiệm dự án")
    public ResponseEntity<APIResponse<JsonNode>> getProjectParticipationHistory(
            @PathVariable Integer projectParticipationId) {
        JsonNode history = auditService.getProjectParticipationHistory(projectParticipationId);
        return APIResponse.build(history); //
    }

    @GetMapping("/skills/{skillId}/history")
    @Operation(summary = "Lấy lịch sử thay đổi của Skill")
    public ResponseEntity<APIResponse<JsonNode>> getSkillHistory(@PathVariable Integer skillId) {
        JsonNode history = auditService.getSkillHistory(skillId);
        return APIResponse.build(history);
    }

    @GetMapping("/user-skills/{userSkillId}/history")
    @Operation(summary = "Lấy lịch sử thay đổi của UserSkill")
    public ResponseEntity<APIResponse<JsonNode>> getUserSkillHistory(@PathVariable Integer userSkillId) {
        JsonNode history = auditService.getUserSkillHistory(userSkillId);
        return APIResponse.build(history);
    }

    @GetMapping("/certificates/{certificateId}/history")
    @Operation(summary = "Lấy lịch sử thay đổi của Certificate")
    public ResponseEntity<APIResponse<JsonNode>> getCertificateHistory(@PathVariable Integer certificateId) {
        JsonNode history = auditService.getCertificateHistory(certificateId);
        return APIResponse.build(history);
    }

    @GetMapping("/tasks/{taskId}/history")
    @Operation(summary = "Lấy lịch sử thay đổi của một Công việc (Task)")
    public ResponseEntity<APIResponse<JsonNode>> getTaskHistory(@PathVariable Integer taskId) {
        JsonNode history = auditService.getTaskHistory(taskId);
        return APIResponse.build(history);
    }

    @GetMapping("/project/{projectId}/history")
    @Operation(summary = "Lấy lịch sử thay đổi của Project")
    public ResponseEntity<APIResponse<JsonNode>> getProjectHistory(@PathVariable Integer projectId) {
        JsonNode history = auditService.getProjectHistory(projectId);
        return APIResponse.build(history);
    }

}
