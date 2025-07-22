package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.config.security.authz.annotations.resources.NotificationPermissions;
import com.chp.chpers.dto.NotificationDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.NotificationTemplateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/notification-templates")
@RequiredArgsConstructor
@Tag(name = "Admin - Quản lý Mẫu Thông báo", description = "API quản lý c   ác mẫu thông báo tự động")
public class NotificationTemplateController {

    private final NotificationTemplateService templateService;

    @PostMapping
    @Operation(summary = "Tạo một mẫu thông báo mới")
    @NotificationPermissions.CanCreateTemplate
    public ResponseEntity<APIResponse<NotificationDTO.TemplateDetail>> createTemplate(@Valid @RequestBody NotificationDTO.CreateTemplateRequest request) {
        return APIResponse.build(templateService.createTemplate(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật một mẫu thông báo")
    @NotificationPermissions.CanUpdateTemplate
    public ResponseEntity<APIResponse<NotificationDTO.TemplateDetail>> updateTemplate(@PathVariable Integer id, @Valid @RequestBody NotificationDTO.UpdateTemplateRequest request) {
        return APIResponse.build(templateService.updateTemplate(id, request));
    }


    @GetMapping("/{id}")
    @Operation(summary = "Lấy chi tiết một mẫu thông báo")
    @NotificationPermissions.CanReadTemplate
    public ResponseEntity<APIResponse<NotificationDTO.TemplateDetail>> getTemplate(@PathVariable Integer id) {
        return APIResponse.build(templateService.getTemplate(id));
    }

    @GetMapping
    @Operation(summary = "Lấy danh sách tất cả các mẫu thông báo")
    @NotificationPermissions.CanReadTemplate
    public ResponseEntity<APIResponse<PaginatedResponse<NotificationDTO.TemplateListItem>>> getAllTemplates(
                                                                                                             @RequestParam(defaultValue = "0") int page,
                                                                                                             @RequestParam(defaultValue = "10") int size,
                                                                                                             @RequestParam(defaultValue = "eventType") String sortBy,
                                                                                                             @RequestParam(defaultValue = "asc") String sortDir
    ) {
        return APIResponse.build(templateService.getAllTemplates(page, size, sortBy, sortDir));
    }
}