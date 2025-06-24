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
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@Tag(name = "Quản lý người dùng", description = "API quản lý tài khoản và thông tin nhân viên")
public class UserController {

    private final UserService userService;

    // 1. Lấy chi tiết thông tin người dùng, bao gồm user, userInfo, hợp đồng, vai trò, phòng ban, công ty
    @GetMapping("/{userId}")
    @Operation(summary = "Lấy thông tin chi tiết của người dùng")
    @UserPermissions.CanRead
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

    // 2. Lấy danh sách người dùng với filter, sort, search theo role, company, department
    @GetMapping("/list")
    @Operation(summary = "Danh sách người dùng với filter, sort, search")
    @UserPermissions.CanRead
    public ResponseEntity<APIResponse<PaginatedResponse<UserListDTO>>> getUserList(
            @RequestParam(name = "role", required = false) String role,
            @RequestParam(name = "department", required = false) String department,
            @RequestParam(name = "company", required = false) String company,
            @RequestParam(name = "sortBy", defaultValue = "username") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "asc") String sortDir,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        PaginatedResponse<UserListDTO> userList = userService.getUserList(role, department, company, sortBy, sortDir, page, size);
        return APIResponse.build(userList);
    }

    // 3. Cập nhật thông tin người dùng (user và userInfo)
    @PutMapping("/{userId}")
    @Operation(summary = "Cập nhật thông tin người dùng")
    @UserPermissions.CanUpdate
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

    @GetMapping("/search")
    @Operation(summary = "Tìm kiếm người dùng theo username hoặc fullname (phân trang)")
    @UserPermissions.CanRead // Assuming similar permissions to /list
    public ResponseEntity<APIResponse<PaginatedResponse<UsersDTO.UserSearchItemDTO>>> searchUsers(
            @RequestParam(name = "searchTerm", required = false) String searchTerm,
            @RequestParam(name = "searchBy", defaultValue = "all") String searchBy,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "sortBy", defaultValue = "username") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "asc") String sortDir
    ) {
        PaginatedResponse<UsersDTO.UserSearchItemDTO> response = userService.searchUsers(searchTerm, searchBy, page, size, sortBy, sortDir);
        return APIResponse.build(response);
    }

    @GetMapping("/search-options")
    @Operation(summary = "Lấy các tùy chọn cho bộ lọc tìm kiếm nâng cao")
    // Không cần quyền đặc biệt, vì đây là dữ liệu để hiển thị form
    public ResponseEntity<APIResponse<FilterOptionsDTO.FilterOptionsResponse>> getSearchFilterOptions() {
        FilterOptionsDTO.FilterOptionsResponse options = userService.getFilterOptions();
        return APIResponse.build(options);
    }


    @PostMapping("/advance-search")
    @Operation(summary = "Tìm kiếm người dùng nâng cao")
    public ResponseEntity<APIResponse<PaginatedResponse<UsersDTO.UserListDTO>>> searchUsersAdvance(
            @RequestBody @Valid UserSearchRequestDTO.UserSearchRequest userSearchRequestDTO
    ) {
        PaginatedResponse<UsersDTO.UserListDTO> response = userService.searchUsers(userSearchRequestDTO);
        return APIResponse.build(response);
    }

}
