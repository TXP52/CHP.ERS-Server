package com.chp.chpers.service;

import com.chp.chpers.dto.auth.*;

public interface AuthService {

    AuthDTO.LoginResponse login(AuthDTO.LoginRequest request);

    AuthDTO.LoginResponse refresh(AuthDTO.RefreshTokenRequest token);

}