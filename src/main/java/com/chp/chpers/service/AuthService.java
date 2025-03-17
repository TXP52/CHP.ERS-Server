package com.chp.chpers.service;

import com.chp.chpers.dto.auth.*;

public interface AuthService {

    LoginResponse login(LoginRequest request);

    LoginResponse refresh(RefreshTokenRequest token);

    RegisterResponse register(RegisterRequest request);
}