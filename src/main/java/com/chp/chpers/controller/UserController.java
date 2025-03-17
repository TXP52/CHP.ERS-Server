package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.user.UserDetailResponse;
import com.chp.chpers.dto.user.UserStatusResponse;
import com.chp.chpers.dto.user.UserFullInfoResponse;
import org.springframework.http.ResponseEntity;
import com.chp.chpers.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.chp.chpers.dto.user.CreateUserDetailRequest;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/detail")
    public ResponseEntity<APIResponse<UserDetailResponse>> getUserDetail() {
        return APIResponse.build(userService.getUserDetail());
    }


}