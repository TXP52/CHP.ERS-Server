package com.chp.chpers.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.databind.JsonNode;

import java.time.LocalDateTime;

/**
 * DTO cho log user ↔ role, có thêm cả userName và roleName để front-end hiển thị dễ hơn
 */
public class AuditDTO {

    public record UserRoleLogDto(
            Long id,
            Integer userId,
            String userName,
            Integer roleId,
            String roleName,
            String action,
            LocalDateTime changedAt,
            String changedBy
    ) {}

    public record RolePermissionLogDto(
            Long id,
            Integer roleId,
            String roleName,
            Integer permissionId,
            String permissionResource,
            String permissionOperation,
            String resourceDescription,
            String action,
            LocalDateTime changedAt,
            String changedBy
    ) {}

    public record History(
         String hisotry
    ){}

    // DTO cho lịch sử thay đổi của task
    @JsonPropertyOrder({
            "taskId",
            "taskKey",
            "version",
            "action",
            "changedBy",
            "avatarChanger",
            "changedAt",
            "snapshot",
            "delta"
    })
    public record TaskHistoryEntry(
            Integer taskId,
            String taskKey,
            Integer version,
            String action,
            String changedBy,
            String avatarChanger,
            String changedAt,
            JsonNode snapshot,
            JsonNode delta
    ) {}
}
