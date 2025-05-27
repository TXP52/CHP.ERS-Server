package com.chp.chpers.service;

import com.chp.chpers.dto.auth.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public interface AuthService {

    AuthDTO.LoginResponse login(AuthDTO.LoginRequest request, HttpServletResponse response);

    AuthDTO.LoginResponse refresh(HttpServletRequest request, HttpServletResponse response);

    void logout(HttpServletRequest request, HttpServletResponse response);
}