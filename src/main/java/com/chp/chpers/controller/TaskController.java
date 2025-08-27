package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.TaskDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/tasks")
@RequiredArgsConstructor
@Tag(name = "Quản lý công việc", description = "CRUD và danh sách công việc")
public class TaskController {

    private final TaskService taskService;

    /*----------  Tạo mới công việc trong dự án ----------*/
    @PostMapping
    @Operation(summary = "Tạo mới công việc trong dự án ")
    @PreAuthorize("@permTask.checkIsProjectMember(#request.projectId)")
    public ResponseEntity<APIResponse<TaskDTO.TaskDetailDTO>> createTask(
            @Valid @RequestBody TaskDTO.CreateTaskRequest request
    ) {
        TaskDTO.TaskDetailDTO result = taskService.createTask(request);

        APIResponse<TaskDTO.TaskDetailDTO> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Tạo task thành công");
        resp.setData(result);

        return ResponseEntity.ok(resp);
    }

    /*----------  Cập nhật công việc ----------*/
    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật công việc")
    @PreAuthorize("@permTask.checkTaskUpdatePermission(#id)")
    public ResponseEntity<APIResponse<Void>> updateTask(
            @PathVariable("id") Integer id,
            @Valid @RequestBody TaskDTO.UpdateTaskRequest request
    ) {
        taskService.updateTask(id, request);

        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Cập nhật task thành công");

        return ResponseEntity.ok(resp);
    }

    /*----------  Xóa (soft delete) công việc ----------*/
    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa (soft delete) công việc")
    @PreAuthorize("@permTask.checkTaskUpdatePermission(#id)")
    public ResponseEntity<APIResponse<String>> deleteTask(@PathVariable Integer id) {
        taskService.deleteTask(id);
        APIResponse<String> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Xóa công việc thành công");
        return ResponseEntity.ok(resp);
    }

    /*----------  Lấy danh sách công việc theo user ----------*/
    @Operation(summary = "Lấy danh sách công việc theo user (có tìm kiếm theo title, tên dự án, phân trang, sắp xếp)")
    @GetMapping("/userTasks")
    public ResponseEntity<APIResponse<PaginatedResponse<TaskDTO.TaskListByUserDTO>>> listTasksByUser(
            @Valid TaskDTO.TaskListByUserSearchRequest request
    ) {
        PaginatedResponse<TaskDTO.TaskListByUserDTO> response = taskService.listTasksByUser(request);
        return APIResponse.build(response);
    }

    @Operation(summary = "Lấy danh sách công việc theo userId (có tìm kiếm theo title, tên dự án, phân trang, sắp xếp)")
    @GetMapping("/userTasks/{userId}")
    public ResponseEntity<APIResponse<PaginatedResponse<TaskDTO.TaskListByUserDTO>>> listTasks(
            @PathVariable Integer userId,
            @Valid TaskDTO.TaskListByUserSearchRequest request
    ) {
        PaginatedResponse<TaskDTO.TaskListByUserDTO> response = taskService.listTasks(request, userId);
        return APIResponse.build(response);
    }

    /*----------  Lấy danh sách công việc theo dự án ----------*/
    @GetMapping("/project/{projectId}/parentTasks")
    @Operation(summary = "Lấy danh sách các công việc gốc (không có cha) của một dự án")
    @PreAuthorize("@permTask.checkIsProjectMember(#projectId)")
    public ResponseEntity<APIResponse<List<TaskDTO.TaskListByProjectDTO>>> getTopLevelTasks(
            @PathVariable Integer projectId,
            @RequestParam(name = "search", required = false) String search) {
        List<TaskDTO.TaskListByProjectDTO> tasks = taskService.getParentTasksByProject(projectId, search);
        return APIResponse.build(tasks);
    }

    /*----------  Lấy danh sách công việc con của một công việc cha ----------*/
    @GetMapping("/parent/{parentId}/childrenTasks")
    @Operation(summary = "Lấy danh sách các công việc con của một công việc cha")
    @PreAuthorize("@permTask.checkProjectMembershipByTaskId(#parentId)")
    public ResponseEntity<APIResponse<List<TaskDTO.TaskListByProjectDTO>>> getChildTasks(
            @PathVariable Integer parentId,
            @RequestParam(name = "search", required = false) String search) {
        List<TaskDTO.TaskListByProjectDTO> tasks = taskService.getChildTasks(parentId, search);
        return APIResponse.build(tasks);
    }

    //*----------  Lấy chi tiết công việc ----------*/
    @GetMapping("/{id}")
    @Operation(summary = "Lấy chi tiết công việc")
//    @PreAuthorize("@permTask.checkTaskDetailReadPermission(#id)")
    public ResponseEntity<APIResponse<TaskDTO.TaskDetailDTO>> getTaskDetail(@PathVariable Integer id) {
        TaskDTO.TaskDetailDTO taskDetail = taskService.getTaskDetail(id);
        return APIResponse.build(taskDetail);
    }

    /*----------  Gán người dùng vào công việc với một vai trò cụ thể ----------*/
    @PostMapping("/assignUserTask")
    @Operation(summary = "Gán một người dùng vào công việc với một vai trò cụ thể")
    @PreAuthorize("@permTask.checkTaskUpdatePermission(#request.taskId)")
    public ResponseEntity<APIResponse<Void>> assignUserToTask(
            @Valid @RequestBody TaskDTO.AssignUserToTaskRequest request) {
        taskService.assignUserToTask(request);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Gán người dùng vào công việc thành công.");
        return ResponseEntity.ok(resp);
    }

    /*----------  Gỡ một người dùng khỏi công việc ----------*/
    @DeleteMapping("/removeUserTask")
    @Operation(summary = "Gỡ một người dùng khỏi công việc")
    @PreAuthorize("@permTask.checkTaskUpdatePermission(#request.taskId)")
    public ResponseEntity<APIResponse<Void>> removeUserFromTask(
            @Valid @RequestBody TaskDTO.AssignUserToTaskRequest request) {
        taskService.removeUserFromTask(request);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Gỡ người dùng khỏi công việc thành công.");
        return ResponseEntity.ok(resp);
    }

    /*----------  Khôi phục một công việc đã bị xóa ----------*/
    @PutMapping("/{id}/restore")
    @Operation(summary = "Khôi phục một công việc đã bị xóa")
    @PreAuthorize("@permTask.checkTaskUpdatePermission(#id)")
    public ResponseEntity<APIResponse<Void>> restoreTask(@PathVariable Integer id) {
        taskService.restoreTask(id);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Khôi phục công việc thành công.");
        return ResponseEntity.ok(resp);
    }

    //*----------  Cập nhật vị trí của một công việc (sắp xếp lại) ----------*/
    @PatchMapping("/positions")
    @Operation(summary = "Cập nhật vị trí của một công việc cha (chỉ sắp xếp lại vị trí)")
    @PreAuthorize("@permTask.checkProjectMembershipByTaskId(#requests.get(0).taskId)")
    public ResponseEntity<APIResponse<Void>> updateTaskPositions(
            @Valid @RequestBody List<TaskDTO.UpdateTaskPositionRequest> requests) {
        taskService.updateTaskPosition(requests);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Cập nhật vị trí các công việc thành công.");
        return ResponseEntity.ok(resp);
    }

    //*----------  Cập nhật vị trí của một công việc con (sắp xếp lại vị trí và có thể chuyển sang cha khác) ----------*/
    @PatchMapping("/{taskId}/structure")
    @Operation(summary = "Thay đổi cấu trúc của một công việc con (sắp xếp lại vị trí và có thể chuyển sang cha khác)")
    @PreAuthorize("@permTask.checkProjectMembershipByTaskId(#taskId)")
    public ResponseEntity<APIResponse<Void>> updateTaskStructure(
            @PathVariable Integer taskId,
            @Valid @RequestBody TaskDTO.UpdateTaskStructureRequest request) {
        taskService.updateTaskStructure(taskId, request);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Thay đổi cấu trúc công việc thành công.");
        return ResponseEntity.ok(resp);
    }

    /*----------  Cập nhật heading của một công việc ----------*/
//    @PatchMapping("/{taskId}/heading")
//    @Operation(summary = "Cập nhật heading của một công việc")
//    public ResponseEntity<APIResponse<Void>> updateTaskHeading(
//            @PathVariable Integer taskId,
//            @RequestParam Integer heading) {
//        taskService.updateTaskHeading(taskId, heading);
//        APIResponse<Void> resp = new APIResponse<>();
//        resp.setSuccess(true);
//        resp.setMessage("Cập nhật heading công việc thành công.");
//        return ResponseEntity.ok(resp);
//    }

    /*----------  Cập nhật 1 phần thông tin của một công việc ----------*/
    @PatchMapping("/{taskId}/part-information")
    @Operation(summary = "Cập nhật một phần thông tin của một công việc")
    @PreAuthorize("@permTask.checkTaskUpdatePermission(#taskId)")
    public ResponseEntity<APIResponse<Void>> updateTaskPartInformation(
            @PathVariable Integer taskId,
            @Valid @RequestBody TaskDTO.UpdateTaskPartInformationRequest request) {
        taskService.updateTaskPartInformation(taskId, request);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Cập nhật thông tin công việc thành công.");
        return ResponseEntity.ok(resp);
    }

    /*----------  Lọc danh sách công việc theo nhiều tiêu chí ----------*/
    @PostMapping("/filterTask")
    @Operation(summary = "Lọc danh sách công việc theo nhiều tiêu chí")
    @PreAuthorize("@permTask.checkIsProjectMember(#filterRequest.projectId)")
    public ResponseEntity<APIResponse<PaginatedResponse<TaskDTO.TaskListByProjectDTO>>> filterTasks(
            @RequestBody TaskDTO.TaskFilterRequest filterRequest) {
        PaginatedResponse<TaskDTO.TaskListByProjectDTO> response = taskService.filterTasks(filterRequest);
        return APIResponse.build(response);
    }

    @PutMapping("/{taskId}/updateTaskStatus")
    @Operation(summary = "Cập nhật trạng thái của công việc ADMIN account, PM, Deputy, Approver (chỉ Assignee cần gửi phê duyệt)")
    @PreAuthorize("@permTask.checkTaskStatusUpdatePermission(#taskId)")
    public ResponseEntity<APIResponse<Void>> updateTaskStatus(
            @PathVariable Integer taskId,
            @Valid @RequestBody TaskDTO.UpdateTaskStatusRequest request) {

        taskService.updateTaskStatus(taskId, request);

        return APIResponse.build(null, "Cập nhật trạng thái công việc thành công.");
    }


    @PatchMapping("/{taskId}/updateTaskNote")
    @Operation(summary = "Cập nhật ghi chú cho một công việc (dành cho tất cả người liên quan)")
    @PreAuthorize("@permTask.checkIsUserRelatedToTask(#taskId)")
    public ResponseEntity<APIResponse<Void>> updateTaskNote(
            @PathVariable Integer taskId,
            @Valid @RequestBody TaskDTO.UpdateTaskNoteRequest request) {

        taskService.updateTaskNote(taskId, request);
        return APIResponse.build(null, "Cập nhật ghi chú thành công.");
    }

    @PutMapping("/{id}/revert")
    @Operation(summary = "Khôi phục trạng thái công việc về 'Đã giao'")
    @PreAuthorize("@permTask.checkTaskRevertPermission(#id)")
    public ResponseEntity<APIResponse<Void>> revertTaskStatus(@PathVariable("id") Integer id) {
        taskService.revertTaskStatusToAssigned(id);
        return APIResponse.build(null, "Khôi phục trạng thái công việc thành công.");
    }
}
