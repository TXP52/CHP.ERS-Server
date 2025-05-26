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
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("auth")
public class AuthController {

    private final AuthService authService;


    @PostMapping("login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @PostMapping("refresh")
    public LoginResponse refresh(@RequestBody RefreshTokenRequest request) {
        return authService.refresh(request);
    }

    @GetMapping("google")                // /auth/google
    public void googleLogin(HttpServletResponse res) throws IOException {
        res.sendRedirect("/oauth2/authorization/google");
    }


}