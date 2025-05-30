package com.chp.chpers.service;

import com.chp.chpers.dto.AuthDTO;

public interface AuthService {

    AuthDTO.LoginResponse login(AuthDTO.LoginRequest request);

    AuthDTO.LoginResponse refresh(AuthDTO.RefreshTokenRequest request);

    void logout(AuthDTO.LogoutRequest request);

    void adminResetPassword(AuthDTO.AdminResetPasswordRequest request);

    AuthDTO.LoginResponse googleLogin(AuthDTO.GoogleLoginRequest request);


}