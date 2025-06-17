package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.TaskDTO;
import com.chp.chpers.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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
}
