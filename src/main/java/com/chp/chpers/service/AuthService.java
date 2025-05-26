package com.chp.chpers.service;

import com.chp.chpers.dto.auth.*;

public interface AuthService {

    LoginResponse refresh(RefreshTokenRequest token);

}