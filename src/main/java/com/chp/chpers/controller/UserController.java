// File: src/main/java/com/chp/chpers/controller/UserController.java
package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.config.security.authz.annotations.resources.UserPermissions;
import com.chp.chpers.dto.FilterOptionsDTO;
import com.chp.chpers.dto.UserSearchRequestDTO;
import com.chp.chpers.dto.UsersDTO;
import com.chp.chpers.dto.UsersDTO.UserDTO;
import com.chp.chpers.dto.UsersDTO.UserListDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.UserService;
import com.chp.chpers.util.CommonUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize; // Thêm import này
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@Tag(name = "Quản lý người dùng", description = "API quản lý tài khoản và thông tin nhân viên")
public class UserController {

    private final UserService userService;

    @GetMapping("/{userId}/unverified-counts")
    @Operation(summary = "Đếm số lượng các mục chưa được xác minh của người dùng")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'USER', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public ResponseEntity<APIResponse<UsersDTO.UnverifiedCountDTO>> getUnverifiedCounts(@PathVariable Integer userId) {
        UsersDTO.UnverifiedCountDTO counts = userService.getUnverifiedCounts(userId);
        return APIResponse.build(counts);
    }

    @GetMapping("/{userId}")
    @Operation(summary = "Lấy thông tin chi tiết của người dùng")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'USER', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public ResponseEntity<APIResponse<UserDTO>> getUserDetail(@PathVariable Integer userId) {
        UserDTO userDetail = userService.getUserDetail(userId);
        return APIResponse.build(userDetail);
    }

    @GetMapping("/profile")
    @Operation(summary = "Lấy thông tin chi tiết của người dùng hiện tại")
    public ResponseEntity<APIResponse<UserDTO>> getUserProfile() {
        UserDTO userDetail = userService.getUserDetail(CommonUtils.getCurrentUserId());
        return APIResponse.build(userDetail);
    }

    @PutMapping("/{userId}")
    @Operation(summary = "Cập nhật thông tin người dùng")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'USER', T(com.chp.chpers.common.constant.OpEnum).UPDATE)")
    public ResponseEntity<APIResponse<String>> updateUser(
            @PathVariable Integer userId,
            @Valid @RequestBody UsersDTO.UserInfoDTO userDTO
    ) {
        userService.updateUser(userId, userDTO);
        APIResponse<String> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Cập nhật thông tin người dùng thành công");
        return ResponseEntity.ok(resp);
    }


    @GetMapping("/list")
    @Operation(summary = "Lấy danh sách người dùng với các bộ lọc và tìm kiếm")
    public ResponseEntity<APIResponse<PaginatedResponse<UserListDTO>>> getUserList(
            @RequestParam(name = "roleId", required = false) Integer roleId,
            @RequestParam(name = "departmentId", required = false) Integer departmentId,
            @RequestParam(name = "companyId", required = false) Integer companyId,
            @RequestParam(name = "searchTerm", required = false) String searchTerm,
            @RequestParam(name = "searchBy", defaultValue = "all") String searchBy,
            @RequestParam(name = "sortBy", defaultValue = "username") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "asc") String sortDir,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        PaginatedResponse<UserListDTO> userList = userService.searchUsersUnified(
                searchTerm, searchBy, page, size, sortBy, sortDir, roleId, departmentId, companyId
        );
        return APIResponse.build(userList);
    }


    @GetMapping("/search-options")
    @Operation(summary = "Lấy các tùy chọn cho bộ lọc tìm kiếm nâng cao")
    public ResponseEntity<APIResponse<FilterOptionsDTO.FilterOptionsResponse>> getSearchFilterOptions() {
        FilterOptionsDTO.FilterOptionsResponse options = userService.getFilterOptions();
        return APIResponse.build(options);
    }


    @PostMapping("/advance-search")
    @Operation(summary = "Tìm kiếm người dùng nâng cao")
    @UserPermissions.CanRead
    public ResponseEntity<APIResponse<PaginatedResponse<UsersDTO.UserListDTO>>> searchUsersAdvance(
            @RequestBody @Valid UserSearchRequestDTO.UserSearchRequest userSearchRequestDTO
    ) {
        PaginatedResponse<UsersDTO.UserListDTO> response = userService.searchUsers(userSearchRequestDTO);
        return APIResponse.build(response);
    }


}