package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.TaskDTO;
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

    @Operation(summary = "Lấy danh sách công việc theo dự án")
    @GetMapping("/project/{projectId}")
    public ResponseEntity<APIResponse<List<TaskDTO.TaskListDTO>>> listTasksByProject(@PathVariable Integer projectId) {
        List<TaskDTO.TaskListDTO> taskListDTO = taskService.listTasksByProject(projectId);
        return APIResponse.build(taskListDTO);
    }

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
}
