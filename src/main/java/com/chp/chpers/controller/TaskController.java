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
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/tasks")
@RequiredArgsConstructor
@Tag(name = "Quản lý công việc", description = "CRUD và danh sách công việc")
public class TaskController {

    private final TaskService taskService;

    /*---------- 1. Lấy danh sách công việc theo dự án ----------*/
    @Operation(summary = "Lấy danh sách công việc theo dự án (có tìm kiếm, phân trang, sắp xếp)")
    @GetMapping("/project")
    public ResponseEntity<APIResponse<PaginatedResponse<TaskDTO.TaskListDTO>>> listTasksByProject(
            @Valid TaskDTO.TaskSearchRequest request
    ) {
        PaginatedResponse<TaskDTO.TaskListDTO> response = taskService.listTasksByProject(request);
        return APIResponse.build(response);
    }

    /*---------- 2. Tạo mới công việc trong dự án ----------*/
    @PostMapping
    @Operation(summary = "Tạo mới công việc trong dự án ")
    public ResponseEntity<APIResponse<TaskDTO.TaskListDTO>> createTask(
            @Valid @RequestBody TaskDTO.CreateTaskRequest request
    ) {
        TaskDTO.TaskListDTO result = taskService.createTask(request);

        APIResponse<TaskDTO.TaskListDTO> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Tạo task thành công");
        resp.setData(result);

        return ResponseEntity.ok(resp);
    }

    /*---------- 3. Cập nhật công việc ----------*/
    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật công việc")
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

    /*---------- 4. Xóa (soft delete) công việc ----------*/
    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa (soft delete) công việc")
    public ResponseEntity<APIResponse<String>> deleteTask(@PathVariable Integer id) {
        taskService.deleteTask(id);
        APIResponse<String> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Xóa công việc thành công");
        return ResponseEntity.ok(resp);
    }
    /*---------- 5. Lấy danh sách công việc theo user ----------*/
    @Operation(summary = "Lấy danh sách công việc theo user (có tìm kiếm, phân trang, sắp xếp)")
    @GetMapping("/user")
    public ResponseEntity<APIResponse<PaginatedResponse<TaskDTO.TaskListByUserDTO>>> listTasksByUser(
            @Valid TaskDTO.TaskListByUserSearchRequest request
    ) {
        PaginatedResponse<TaskDTO.TaskListByUserDTO> response = taskService.listTasksByUser(request);
        return APIResponse.build(response);
    }
}
