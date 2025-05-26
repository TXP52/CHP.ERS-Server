package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.StatusEnum;
import com.chp.chpers.common.constant.UserTypeEnum;
import com.chp.chpers.common.util.SequenceGenerator;
import com.chp.chpers.constant.ClaimConstant;
import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.dto.auth.*;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.model.CredentialPayload;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.service.AuthService;
import com.chp.chpers.service.JwtService;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
@Service
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final AuthenticationProvider authenticationProvider;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;


    @Value("${jwt.expiration}")
    private long jwtExpiration;


    @Override
    public LoginResponse refresh(RefreshTokenRequest request) {

        final Claims claims = jwtService.extractClaim(request.getRefreshToken(), c -> c);

        final String tokenType = claims.get(ClaimConstant.TOKEN_TYPE, String.class);
        if (!ClaimConstant.REFRESH_TOKEN.equals(tokenType)) {
            throw new APIException(ErrorEnum.INVALID_INPUT_COMMON, "Token invalid");
        }

        final LoginResponse loginResponse = new LoginResponse();

        final Long userId = claims.get(ClaimConstant.AUTH_USER_ID, Long.class);
        final String name = claims.get(ClaimConstant.AUTH_USER_NAME, String.class);
        final Object roleObject = claims.get(ClaimConstant.AUTH_USER_ROLES, Object.class);
        List<String> roles = new ArrayList<>();
        if (roleObject instanceof List<?>) {
            roles = ((List<?>) roleObject).stream()
                    .map(String::valueOf)
                    .toList();
        }

        Map<String, Object> newClaims = buildClaimsFromAuthentication(name, userId, roles);
        loginResponse.setAccessToken(jwtService.generateToken(name, newClaims));
        loginResponse.setExpiresIn(System.currentTimeMillis() + jwtExpiration);
        loginResponse.setRoles(roles);

        return loginResponse;
    }



    private Map<String, Object> buildClaimsFromAuthentication(String username, Long userId, List<String> roles) {
        final Map<String, Object> claims = new LinkedHashMap<>();
        claims.put(ClaimConstant.AUTH_USER_ID, userId);
        claims.put(ClaimConstant.AUTH_USER_NAME, username);
        claims.put(ClaimConstant.AUTH_USER_ROLES, roles);
        claims.put(ClaimConstant.TOKEN_TYPE, ClaimConstant.ACCESS_TOKEN);
        return claims;
    }

}
