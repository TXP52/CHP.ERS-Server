package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.UsersDTO;
import com.chp.chpers.dto.UsersDTO.UserDTO;
import com.chp.chpers.dto.UsersDTO.UserListDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.UserService;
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
    public ResponseEntity<APIResponse<UserDTO>> getUserDetail(@PathVariable Integer userId) {
        UserDTO userDetail = userService.getUserDetail(userId);
        return APIResponse.build(userDetail);
    }

    // 2. Lấy danh sách người dùng với filter, sort, search theo role, company, department
    @GetMapping("/list")
    @Operation(summary = "Danh sách người dùng với filter, sort, search")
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

    // 4. Cập nhật thông tin hợp đồng của người dùng
    @PutMapping("/{userId}/contracts")
    @Operation(summary = "Cập nhật thông tin hợp đồng của người dùng")
    public ResponseEntity<APIResponse<String>> updateUserContract(
            @PathVariable Integer userId,
            @Valid @RequestBody UsersDTO.EmployeeContractDTO employeeContract
    ) {
        userService.updateUserContract(userId, employeeContract);

        APIResponse<String> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Cập nhật thông tin hợp đồng thành công");
        return ResponseEntity.ok(resp);
    }
}
