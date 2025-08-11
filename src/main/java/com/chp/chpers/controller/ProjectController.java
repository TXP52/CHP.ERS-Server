// chp-cdc/chp-ers.server/CHP-CDC-CHP-ERS.Server-61e32690e6db178f1106ffb36679886be5e3096e/src/main/java/com/chp/chpers/controller/ProjectController.java
package com.chp.chpers.controller;


import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.util.CommonUtil;
import com.chp.chpers.dto.CompanyDTO;
import com.chp.chpers.dto.DepartmentDTO;
import com.chp.chpers.dto.ProjectDTO;
import com.chp.chpers.dto.UsersDTO; // Thêm import
import com.chp.chpers.entity.CompanyEntity;
import com.chp.chpers.entity.DepartmentEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.CompanyRepository;
import com.chp.chpers.repository.DepartmentRepository;
import com.chp.chpers.repository.ProjectRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.service.ProjectService;
import com.chp.chpers.util.CommonUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/projects")
@RequiredArgsConstructor
@Tag(name = "Quản lý dự án", description = "API CRUD cho dự án")
public class ProjectController {

    private final ProjectService projectService;
    private final DepartmentRepository departmentRepo;
    private final CompanyRepository companyRepo;
    private final UserRepository userRepo;
    private final ProjectRepository projectRepo;

    /*---------- 1. Tạo dự án ----------*/
    @PostMapping
    @Operation(summary = "Tạo mới dự án")
    public ResponseEntity<APIResponse<Integer>> createProject(
            @Valid @RequestBody ProjectDTO.CreateProjectRequest req) {

        // 1. Kiểm tra ngày bắt đầu và kết thúc
        if (req.startDate() != null && req.endDate() != null && req.startDate().isAfter(req.endDate())) {
            throw new APIException(ErrorEnum.ENDDATE_GREATER_THAN_STARTDATE, "Ngày bắt đầu không được sau ngày kết thúc.");
        }

        // 2. Kiểm tra sự tồn tại của dự án cha (nếu có)
        if (req.parentId() != null && projectRepo.findByIdAndIsDeletedFalse(req.parentId()) == null) {
            throw new APIException(ErrorEnum.PARENT_PROJECT_NOT_FOUND, "Không tìm thấy dự án cha với ID: " + req.parentId());
        }

        UserEntity projectManager = userRepo.findById(req.projectManagerId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy projectManagerId: " + req.projectManagerId()));

        var projectManagerDto = new UsersDTO.UserSearchItemDTO(
                projectManager.getId(),
                projectManager.getUsername(),
                CommonUtil.generateFullName(projectManager.getUserInfo()),
                projectManager.getAvatarUrl()
        );

        DepartmentEntity department = null;
        if (req.departmentsId() != null) {
            department = departmentRepo.findByIdAndIsDeletedFalse(req.departmentsId());
            if (department == null) {
                throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy phòng ban với ID: " + req.departmentsId());
            }
        }

        CompanyEntity company = null;
        if (req.companiesId() != null) {
            company = companyRepo.findByIdAndIsDeletedFalse(req.companiesId());
            if (company == null) {
                throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy công ty với ID: " + req.companiesId());
            }
        }

        var payload = new ProjectDTO.CreateProjectPayload(
                req.name(), req.description(),
                req.projectManagerId(), projectManagerDto,
                req.startDate(), req.endDate(), req.type(),
                req.fundingSource(), req.investorName(),
                req.departmentsId(), department != null ? department.getName() : null,
                req.companiesId(), company != null ? company.getName() : null,
                req.linkFolder(), req.estimatedStartDate(), req.estimatedEndDate(),
                req.warrantyEndDate(), req.parentId()
        );

        Integer id = projectService.createProject(payload);
        APIResponse<Integer> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Tạo dự án thành công");
        resp.setData(id);
        return ResponseEntity.ok(resp);
    }

    /*---------- 2. Cập nhật dự án ----------*/
    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật dự án")
    @PreAuthorize("@permProject.checkProjectUpdatePermission(#id)")
    public ResponseEntity<APIResponse<Void>> updateProject(
            @PathVariable Integer id,
            @Valid @RequestBody ProjectDTO.UpdateProjectRequest request) {

        if (projectRepo.findByIdAndIsDeletedFalse(id) == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy dự án id: " + id);
        }

        if (request.startDate() != null && request.endDate() != null && request.startDate().isAfter(request.endDate())) {
            throw new APIException(ErrorEnum.ENDDATE_GREATER_THAN_STARTDATE, "Ngày bắt đầu không được sau ngày kết thúc.");
        }

        projectService.updateProject(id, request);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Cập nhật dự án thành công");
        return ResponseEntity.ok(resp);
    }

    /*---------- 3. Vô hiệu hoá dự án ----------*/
    @DeleteMapping("/{id}")
    @Operation(summary = "Vô hiệu hoá dự án (soft delete)")
    @PreAuthorize("@permProject.checkProjectUpdatePermission(#id)")
    public ResponseEntity<APIResponse<Void>> disableProject(@PathVariable Integer id) {
        projectService.disableProject(id);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Vô hiệu hoá dự án thành công");
        return ResponseEntity.ok(resp);
    }

    /*---------- 4. Chi tiết dự án ----------*/
    @GetMapping("/{id}")
    @Operation(summary = "Lấy chi tiết dự án")
    public ResponseEntity<APIResponse<ProjectDTO.ProjectDetail>> getProjectDetail(@PathVariable Integer id) {
        ProjectDTO.ProjectDetail projectDetail = projectService.getProjectDetail(id);
        return APIResponse.build(projectDetail);
    }

    /*---------- 5. Danh sách dự án ----------*/
    @GetMapping
    @Operation(summary = "Danh sách dự án")
    public ResponseEntity<APIResponse<PaginatedResponse<ProjectDTO.ProjectListResponse>>> getProjectList(
            @RequestParam(name = "searchName", required = false) String searchName,
            @RequestParam(name = "companyName", required = false) String companyName,
            @RequestParam(name = "type", required = false) String type,
            @RequestParam(name = "sortBy", defaultValue = "createdAt") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "desc") String sortDir,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        PaginatedResponse<ProjectDTO.ProjectListResponse> response = projectService.getProjectList(searchName, companyName, type, sortBy, sortDir, page, size);
        return APIResponse.build(response);
    }

    /*---------- 6. Danh sách dự án theo phòng ban ----------*/
    @GetMapping("/by-department/{departmentId}")
    @Operation(summary = "Lấy danh sách dự án theo phòng ban")
    public ResponseEntity<APIResponse<PaginatedResponse<ProjectDTO.ProjectListResponse>>> getProjectsByDepartment(
            @PathVariable Integer departmentId,
            @RequestParam(name = "searchName", required = false) String searchName,
            @RequestParam(name = "sortBy", defaultValue = "createdAt") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "desc") String sortDir,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        PaginatedResponse<ProjectDTO.ProjectListResponse> response = projectService.getProjectsByDepartment(departmentId, searchName, sortBy, sortDir, page, size);
        return APIResponse.build(response);
    }

    /*---------- 7. Danh sách dự án theo công ty ----------*/
    @GetMapping("/by-company/{companyId}")
    @Operation(summary = "Lấy danh sách dự án theo công ty")
    public ResponseEntity<APIResponse<PaginatedResponse<ProjectDTO.ProjectListResponse>>> getProjectsByCompany(
            @PathVariable Integer companyId,
            @RequestParam(name = "searchName", required = false) String searchName,
            @RequestParam(name = "sortBy", defaultValue = "createdAt") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "desc") String sortDir,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        PaginatedResponse<ProjectDTO.ProjectListResponse> response = projectService.getProjectsByCompany(companyId, searchName, sortBy, sortDir, page, size);
        return APIResponse.build(response);
    }

    /*---------- 8. Danh sách dự án của người dùng hiện tại ----------*/
    @GetMapping("/by-current-user")
    @Operation(summary = "Lấy danh sách dự án của người dùng hiện tại")
    public ResponseEntity<APIResponse<PaginatedResponse<ProjectDTO.ProjectListOfCurrentUserResponse>>> getProjectsByCurrentUser(
            @RequestParam(name = "searchName", required = false) String searchName,
            @RequestParam(name = "sortBy", defaultValue = "createdAt") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "desc") String sortDir,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        PaginatedResponse<ProjectDTO.ProjectListOfCurrentUserResponse> response = projectService.getProjectsByCurrentUser(searchName, sortBy, sortDir, page, size);
        return APIResponse.build(response);
    }

    /*---------- 9. Khôi phục dự án đã vô hiệu hoá ----------*/
    @PutMapping("/restore/{id}")
    @Operation(summary = "Khôi phục dự án đã vô hiệu hoá")
    public ResponseEntity<APIResponse<Void>> restoreProject(@PathVariable Integer id) {
        projectService.restoreProject(id);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Khôi phục dự án thành công");
        return ResponseEntity.ok(resp);
    }

    /*---------- 10. Gán nhân viên vào dự án ----------*/
    @PostMapping("/{projectId}/assign-employee")
    @Operation(summary = "Gán nhân viên vào dự án")
    @PreAuthorize("@permProject.checkProjectPermissionManagementPermission(#projectId)")
    public ResponseEntity<APIResponse<Void>> assignEmployeeToProject(
            @PathVariable Integer projectId,
            @Valid @RequestBody ProjectDTO.AssignEmployeeRequest req) {
        projectService.assignEmployeeToProject(projectId, req);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Gán nhân viên vào dự án thành công");
        return ResponseEntity.ok(resp);
    }

    /*---------- 11. Lấy danh sách phân quyền trong dự án ----------*/
    @GetMapping("/{projectId}/permissions")
    @Operation(summary = "Lấy danh sách phân quyền trong dự án")
    public ResponseEntity<APIResponse<PaginatedResponse<ProjectDTO.ProjectPermissionListResponse>>> getProjectPermissions(
            @PathVariable Integer projectId,
            @RequestParam(name = "searchName", required = false) String searchName,
            @RequestParam(name = "sortBy", defaultValue = "userName") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "asc") String sortDir,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size) {
        PaginatedResponse<ProjectDTO.ProjectPermissionListResponse> permissions = projectService.getProjectPermissionsList(projectId, searchName, sortBy, sortDir, page, size);
        return APIResponse.build(permissions);
    }

    /*---------- 12. Xoá nhân viên khỏi dự án ----------*/
    @DeleteMapping("/{projectId}/remove-employee/{userId}")
    @Operation(summary = "Xoá nhân viên khỏi dự án")
    @PreAuthorize("@permProject.checkProjectPermissionManagementPermission(#projectId)")
    public ResponseEntity<APIResponse<Void>> removeEmployeeFromProject(
            @PathVariable Integer projectId,
            @PathVariable Integer userId) {
        projectService.removeEmployeeFromProject(projectId, userId);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Xoá nhân viên khỏi dự án thành công");
        return ResponseEntity.ok(resp);
    }

    /*---------- 13. Lấy vai trò của người dùng trong dự án ----------*/
    @GetMapping("/{projectId}/my-role")
    @Operation(summary = "Lấy vai trò của người dùng qua token và quyền trong một dự án cụ thể")
    public ResponseEntity<APIResponse<ProjectDTO.ProjectRoleDTO>> getMyRoleInProject(@PathVariable Integer projectId) {
        Integer currentUserId = CommonUtils.getCurrentUserId();
        if (currentUserId == null) {
            // Trường hợp không xác định được user, có thể do token không hợp lệ
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Không thể xác thực người dùng.");
        }
        ProjectDTO.ProjectRoleDTO roleDto = projectService.getUserRoleInProject(projectId, currentUserId);
        return APIResponse.build(roleDto);
    }

    /*---------- 14. Lấy tổng quan dự án ----------*/
    @GetMapping("/{projectId}/projectOverview")
    @Operation(summary = "Lấy dữ liệu tổng quan của một dự án")
    public ResponseEntity<APIResponse<ProjectDTO.ProjectOverviewDTO>> getProjectOverview(
            @PathVariable Integer projectId) {
        ProjectDTO.ProjectOverviewDTO overview = projectService.getProjectOverview(projectId);
        return APIResponse.build(overview);
    }

    /*---------- 15. Cập nhật role trong dự án ----------*/
    @PutMapping("/{projectId}/roleUpdate/{userId}")
    @Operation(summary = "Cập nhật vai trò của nhân viên trong dự án")
    @PreAuthorize("@permProject.checkProjectPermissionManagementPermission(#projectId)")
    public ResponseEntity<APIResponse<Void>> updateEmployeeRoleInProject(
            @PathVariable Integer projectId,
            @PathVariable Integer userId,
            @RequestParam String roleUpdate) {

        projectService.updateEmployeeRoleInProject(projectId, userId, roleUpdate);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Cập nhật vai trò của nhân viên trong dự án thành công");
        return ResponseEntity.ok(resp);
    }

    /*---------- 16. Đếm tổng số task đang hoạt động của người dùng hiện tại ----------*/
    @GetMapping("/my-tasks/count")
    @Operation(summary = "Đếm tổng số task đang hoạt động của người dùng hiện tại")
    public ResponseEntity<APIResponse<ProjectDTO.UserTotalTaskCountDTO>> countTotalActiveTasksForCurrentUser() {
        ProjectDTO.UserTotalTaskCountDTO response = projectService.countTotalActiveTasksForCurrentUser();
        return APIResponse.build(response);
    }
}