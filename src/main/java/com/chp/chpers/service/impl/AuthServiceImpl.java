package com.chp.chpers.service.impl;

import com.chp.chpers.constant.ClaimConstant;
import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.dto.auth.*;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.entity.RoleEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.UserEntityRepository;
import com.chp.chpers.service.AuthService;
import com.chp.chpers.service.JwtService;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
@Service
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final JwtService jwtService;
    private final UserEntityRepository userEntityRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationProvider authProvider;



    @Value("${jwt.expiration}")
    private long jwtExpiration;


    @Override
    public AuthDTO.LoginResponse login(AuthDTO.LoginRequest request) {
        // 1) Xác thực bằng provider (sẽ so khớp passwordEncoder bên trong)
        Authentication auth = authProvider.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.username(), request.password()));

        UserEntity user = userEntityRepository.findByEmail(request.username())
                .orElseThrow(() ->
                        new APIException(ErrorEnum.NOT_FOUND,"User"));

        // 2) Lấy role
        List<String> roles = user.getRoles().stream()
                .map(RoleEntity::getName)
                .toList();

        // 3) Claims chung
        Map<String,Object> claims = Map.of(
                ClaimConstant.AUTH_USER_ID,    user.getId(),
                ClaimConstant.AUTH_USER_NAME,  user.getEmail(),
                ClaimConstant.AUTH_USER_ROLES, roles
        );

        // 4) Generate JWT
        String accessToken  = jwtService.generateToken(claims, auth);
        String refresh = jwtService.generateRefreshToken(claims, auth);

        // 5) Lưu refresh vào DB
        user.setRefreshToken(refresh);
        user.setUpdatedAt(LocalDateTime.now());
        userEntityRepository.save(user);

        return new AuthDTO.LoginResponse(
                accessToken,
                refresh,
                System.currentTimeMillis() + jwtExpiration);
    }


    @Override
    public AuthDTO.LoginResponse refresh(AuthDTO.RefreshTokenRequest request) {

        final Claims claims = jwtService.extractClaim(request.refreshToken(), c -> c);

        final String tokenType = claims.get(ClaimConstant.TOKEN_TYPE, String.class);
        if (!ClaimConstant.REFRESH_TOKEN.equals(tokenType)) {
            throw new APIException(ErrorEnum.INVALID_INPUT_COMMON, "Token invalid");
        }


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
        String newAccessToken = jwtService.generateToken(newClaims, null);
        String newRefreshToken = jwtService.generateRefreshToken(newClaims, null);


        return new AuthDTO.LoginResponse(
                newAccessToken,
                newRefreshToken,
                System.currentTimeMillis() + jwtExpiration);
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
