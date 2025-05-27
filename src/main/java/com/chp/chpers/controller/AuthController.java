package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.auth.*;
import com.chp.chpers.service.AuthService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequiredArgsConstructor
@RequestMapping("auth")
public class AuthController {

    private final AuthService authService;


    @PostMapping("login")
    public ResponseEntity<APIResponse<AuthDTO.LoginResponse>> login(
            @Valid @RequestBody AuthDTO.LoginRequest req) {
        return APIResponse.build(authService.login(req));
    }

    @PostMapping("refresh")
    public ResponseEntity<APIResponse<AuthDTO.LoginResponse>> refresh(
            @RequestBody AuthDTO.RefreshTokenRequest request) {
        return APIResponse.build(authService.refresh(request));
    }

    @GetMapping("google")
    public void googleLogin(HttpServletResponse res) throws IOException {
        res.sendRedirect("/oauth2/authorization/google");
    }


}