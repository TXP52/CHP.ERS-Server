package com.chp.chpers.common.util;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

import com.chp.chpers.common.constant.UserTaskEnum;
import com.chp.chpers.entity.TaskEntity;
import com.chp.chpers.entity.UserTaskEntity;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.MDC;

import static com.chp.chpers.util.CommonUtils.MAPPER;

public class LogUtil {

    public static void generateCorrelationId() {
        SecureRandom secureRandom = new SecureRandom();
        byte[] randomBytes = new byte[20];
        secureRandom.nextBytes(randomBytes);
        String correlationId = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
        MDC.put("correlationId", correlationId);
    }

    public static String getCorrelationId() {
        return MDC.get("correlationId");
    }

    // Chuyển đổi danh sách UserTaskEntity thành ObjectNode chứa thông tin người thực hiện, người giao, người duyệt và người quan sát
    public static ObjectNode toUserAssignmentsSnapshot(List<UserTaskEntity> userTasks) {
        ObjectNode assignmentsNode = MAPPER.createObjectNode();
        if (userTasks == null || userTasks.isEmpty()) {
            return assignmentsNode;
        }

        // Helper để lấy tên user, tránh lặp code
        java.util.function.Function<UserTaskEntity, String> getUserName = ut ->
                ut.getUsers() != null ? ut.getUsers().getUsername() : "N/A";

        // Gán người thực hiện (Assignee)
        userTasks.stream()
                .filter(ut -> UserTaskEnum.ASSIGNEE.getCode().equals(ut.getRole()))
                .findFirst()
                .ifPresent(ut -> assignmentsNode.put("assignee", getUserName.apply(ut)));

        // Gán người giao (Assigner)
        userTasks.stream()
                .filter(ut -> UserTaskEnum.ASSIGNER.getCode().equals(ut.getRole()))
                .findFirst()
                .ifPresent(ut -> assignmentsNode.put("assigner", getUserName.apply(ut)));

        // Gán người duyệt (Approver)
        userTasks.stream()
                .filter(ut -> UserTaskEnum.APPROVER.getCode().equals(ut.getRole()))
                .findFirst()
                .ifPresent(ut -> assignmentsNode.put("approver", getUserName.apply(ut)));

        // Gán người quan sát (Observers)
        List<String> observerNames = userTasks.stream()
                .filter(ut -> UserTaskEnum.OBSERVER.getCode().equals(ut.getRole()))
                .map(getUserName)
                .collect(Collectors.toList());

        if (!observerNames.isEmpty()) {
            assignmentsNode.putPOJO("observers", observerNames);
        }

        return assignmentsNode;
    }

    // Chuyển đổi TaskEntity thành ObjectNode chứa thông tin công việc
    public static ObjectNode toTaskSnapshot(TaskEntity task) {
        ObjectNode node = MAPPER.createObjectNode();
        node.put("id", task.getId());
        node.put("heading", task.getHeading());
        node.put("title", task.getTitle());
        node.put("content", task.getContent());
        node.put("status", task.getStatus());
        node.put("note", task.getNote());
        node.put("deadline", task.getDeadline() != null ? task.getDeadline().toString() : null);
        node.put("description", task.getDescription());
        node.put("updatedAt", task.getUpdatedAt() != null ? task.getUpdatedAt().toString() : null);
        node.put("updatedBy", task.getUpdatedBy());
        node.put("version", task.getVersion());
        return node;
    }
}
