package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.config.security.authz.annotations.resources.AuditLogPermissions; // Import mới
import com.chp.chpers.dto.AuditDTO.UserRoleLogDto;
import com.chp.chpers.dto.AuditDTO.RolePermissionLogDto;
import com.chp.chpers.dto.AuthzDTO;
import com.chp.chpers.service.AuditService;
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
@Tag(name = "Audit - Lịch sử thay đổi", description = "APIs truy xuất lịch sử thay đổi của các đối tượng trong hệ thống")
public class AuditController {

    private final AuditService auditService;

    @GetMapping("/role/{id}")
    @Operation(summary = "Lấy lịch sử thay đổi của một vai trò (Role)")
    @AuditLogPermissions.CanRead
    public ResponseEntity<APIResponse<JsonNode>> getRoleLog(@PathVariable Integer id) {
        JsonNode history = auditService.getRoleLog(id);
        return APIResponse.build(history);
    }

    @GetMapping("/user-roles")
    @AuditLogPermissions.CanRead
    @Operation(summary = "Lấy toàn bộ lịch sử gán/gỡ vai trò của tất cả người dùng")
    public ResponseEntity<APIResponse<List<UserRoleLogDto>>> getAllUserRoleLogs() {
        List<UserRoleLogDto> logs = auditService.getAllUserRoleLogs();
        return APIResponse.build(logs);
    }

    @GetMapping("/user-roles/{userId}")
    @AuditLogPermissions.CanRead
    @Operation(summary = "Lấy lịch sử gán/gỡ vai trò của một người dùng cụ thể")
    public ResponseEntity<APIResponse<List<UserRoleLogDto>>> getUserRoleLogs(
            @PathVariable Integer userId) {
        List<UserRoleLogDto> logs = auditService.getUserRoleLogs(userId);
        return APIResponse.build(logs);
    }

    @GetMapping("/role-permissions")
    @AuditLogPermissions.CanRead
    @Operation(summary = "Lấy toàn bộ lịch sử gán/gỡ quyền của tất cả vai trò")
    public ResponseEntity<APIResponse<List<RolePermissionLogDto>>> getAllRolePermissionLogs() {
        List<RolePermissionLogDto> logs = auditService.getAllRolePermissionLogs();
        return APIResponse.build(logs);
    }

    @GetMapping("/role-permissions/{roleId}")
    @AuditLogPermissions.CanRead
    @Operation(summary = "Lấy lịch sử gán/gỡ quyền của một vai trò cụ thể")
    public ResponseEntity<APIResponse<List<RolePermissionLogDto>>> getRolePermissionLogs(
            @PathVariable Integer roleId) {
        List<RolePermissionLogDto> logs = auditService.getRolePermissionLogs(roleId);
        return APIResponse.build(logs);
    }

    @GetMapping("/users/{userId}/direct-permissions")
    @AuditLogPermissions.CanRead
    @Operation(summary = "Lấy danh sách quyền được gán trực tiếp của một người dùng")
    public ResponseEntity<APIResponse<List<AuthzDTO.PermissionForUserDto>>> getDirectPermissionsOfUser(
            @PathVariable Integer userId) {
        List<AuthzDTO.PermissionForUserDto> perms = auditService.getResourcesByUser(userId);
        return APIResponse.build(perms);
    }

    @GetMapping("/usersInfo/{userId}")
    @AuditLogPermissions.CanRead
    @Operation(summary = "Lấy lịch sử thay đổi thông tin cá nhân của người dùng")
    public ResponseEntity<APIResponse<JsonNode>> getUserInfoHistory(
            @PathVariable Integer userId) {
        JsonNode history = auditService.getHistoryforUserInfo(userId);
        return APIResponse.build(history);
    }

    @GetMapping("/contracts/{contractId}")
    @AuditLogPermissions.CanRead
    @Operation(summary = "Lấy lịch sử thay đổi của một hợp đồng nhân viên")
    public ResponseEntity<APIResponse<JsonNode>> getContractHistory(
            @PathVariable Integer contractId) {
        JsonNode history = auditService.getHistoryForEmployeeContract(contractId);
        return APIResponse.build(history);
    }

    @GetMapping("/departments/{id}")
    @AuditLogPermissions.CanRead
    @Operation(summary = "Lấy lịch sử thay đổi của một phòng ban")
    public ResponseEntity<APIResponse<JsonNode>> getDepartmentHistory(@PathVariable Integer id) {
        JsonNode history = auditService.getDepartmentHistory(id);
        return APIResponse.build(history);
    }

    @GetMapping("/companies/{id}")
    @AuditLogPermissions.CanRead
    @Operation(summary = "Lấy lịch sử thay đổi của một công ty")
    public ResponseEntity<APIResponse<JsonNode>> getCompanyHistory(@PathVariable Integer id) {
        JsonNode history = auditService.getCompanyHistory(id);
        return APIResponse.build(history);
    }

    @GetMapping("/work-experiences/{workExperienceId}/history")
    @AuditLogPermissions.CanRead
    @Operation(summary = "Lấy lịch sử thay đổi của một kinh nghiệm làm việc")
    public ResponseEntity<APIResponse<JsonNode>> getWorkExperienceHistory(
            @PathVariable Integer workExperienceId) {
        JsonNode history = auditService.getWorkExperienceHistory(workExperienceId);
        return APIResponse.build(history);
    }

    @GetMapping("/project-participations/{projectParticipationId}/history")
    @Operation(summary = "Lấy lịch sử thay đổi của một kinh nghiệm dự án")
    @AuditLogPermissions.CanRead
    public ResponseEntity<APIResponse<JsonNode>> getProjectParticipationHistory(
            @PathVariable Integer projectParticipationId) {
        JsonNode history = auditService.getProjectParticipationHistory(projectParticipationId);
        return APIResponse.build(history);
    }

    @GetMapping("/skills/{skillId}/history")
    @Operation(summary = "Lấy lịch sử thay đổi của một kỹ năng")
    @AuditLogPermissions.CanRead
    public ResponseEntity<APIResponse<JsonNode>> getSkillHistory(@PathVariable Integer skillId) {
        JsonNode history = auditService.getSkillHistory(skillId);
        return APIResponse.build(history);
    }

    @GetMapping("/user-skills/{userSkillId}/history")
    @Operation(summary = "Lấy lịch sử thay đổi của một kỹ năng của nhân viên")
    @AuditLogPermissions.CanRead
    public ResponseEntity<APIResponse<JsonNode>> getUserSkillHistory(@PathVariable Integer userSkillId) {
        JsonNode history = auditService.getUserSkillHistory(userSkillId);
        return APIResponse.build(history);
    }

    @GetMapping("/certificates/{certificateId}/history")
    @Operation(summary = "Lấy lịch sử thay đổi của một chứng chỉ")
    @AuditLogPermissions.CanRead
    public ResponseEntity<APIResponse<JsonNode>> getCertificateHistory(@PathVariable Integer certificateId) {
        JsonNode history = auditService.getCertificateHistory(certificateId);
        return APIResponse.build(history);
    }

    @GetMapping("/tasks/{taskId}/history")
    @Operation(summary = "Lấy lịch sử thay đổi của một công việc (Task)")
    @AuditLogPermissions.CanRead
    public ResponseEntity<APIResponse<JsonNode>> getTaskHistory(@PathVariable Integer taskId) {
        JsonNode history = auditService.getTaskHistory(taskId);
        return APIResponse.build(history);
    }

    @GetMapping("/project/{projectId}/history")
    @Operation(summary = "Lấy lịch sử thay đổi của một dự án")
    @AuditLogPermissions.CanRead
    public ResponseEntity<APIResponse<JsonNode>> getProjectHistory(@PathVariable Integer projectId) {
        JsonNode history = auditService.getProjectHistory(projectId);
        return APIResponse.build(history);
    }
}