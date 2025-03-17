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
    public LoginResponse login(LoginRequest request) {
        final LoginResponse loginResponse = new LoginResponse();

        try {
            final Authentication authentication = this.authenticationProvider.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(),
                            request.getPassword()));

            List<String> roles = List.of("USER");

            Map<String, Object> claims = new LinkedHashMap<>();
            if (authentication.getCredentials() instanceof CredentialPayload credentialPayload) {
                claims = buildClaimsFromAuthentication(credentialPayload.getUsername(),
                        credentialPayload.getUserId(), roles);
            }
            claims.put(ClaimConstant.TOKEN_TYPE, ClaimConstant.ACCESS_TOKEN);
            loginResponse.setAccessToken(jwtService.generateToken(claims, authentication));

            claims.put(ClaimConstant.TOKEN_TYPE, ClaimConstant.REFRESH_TOKEN);
            loginResponse.setRefreshToken(jwtService.generateRefreshToken(claims, authentication));

            loginResponse.setExpiresIn(System.currentTimeMillis() + jwtExpiration);
            loginResponse.setRoles(roles);

        } catch (Exception e) {
            throw new APIException(ErrorEnum.INVALID_CREDENTIALS);
        }
        return loginResponse;
    }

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

    @Override
    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        validateRegisterRequest(request);
        UserEntity user = buildUserFromCreateRequest(request);

        try {
            UserEntity savedUser = userRepository.save(user);
            if (savedUser == null) {
                throw new APIException(ErrorEnum.SYSTEM_ERROR);
            }
            return RegisterResponse.builder()
                    .id(savedUser.getId())
                    .username(savedUser.getUsername())
                    .enable(savedUser.getEnable())
                    .status(savedUser.getStatus())
                    .userType(savedUser.getUserType())
                    .email(savedUser.getEmail())
                    .phoneNumber(savedUser.getMobile())
                    .createdAt(savedUser.getCreatedAt())
                    .updatedAt(savedUser.getUpdatedAt())
                    .build();
        } catch (Exception e) {
            log.error("Failed to register user", e);
            throw new APIException(ErrorEnum.SYSTEM_ERROR);
        }
    }

    private void validateRegisterRequest(RegisterRequest request) {
        if (request.getMobile() == null || request.getMobile().isEmpty()) {
            throw new APIException(ErrorEnum.INVALID_INPUT_COMMON, "Thông tin số điện thoại không được trống");
        }
        if (request.getPassword() == null || request.getPassword().isEmpty()) {
            throw new APIException(ErrorEnum.INVALID_INPUT_COMMON, "Thông tin password không được trống");
        }
        if (userRepository.findOneByUsername(request.getMobile()).isPresent()) {
            throw new APIException(ErrorEnum.USER_EXIST);
        }
        if (userRepository.findByMobile(request.getMobile()).isPresent()) {
            throw new APIException(ErrorEnum.PHONE_NUMBER_EXIST);
        }
    }
    private Map<String, Object> buildClaimsFromAuthentication(String username, Long userId, List<String> roles) {
        final Map<String, Object> claims = new LinkedHashMap<>();
        claims.put(ClaimConstant.AUTH_USER_ID, userId);
        claims.put(ClaimConstant.AUTH_USER_NAME, username);
        claims.put(ClaimConstant.AUTH_USER_ROLES, roles);
        claims.put(ClaimConstant.TOKEN_TYPE, ClaimConstant.ACCESS_TOKEN);
        return claims;
    }

    private UserEntity buildUserFromCreateRequest(RegisterRequest request) {
        LocalDateTime now = LocalDateTime.now();
        return UserEntity.builder()
                .username(request.getMobile())
                .password(passwordEncoder.encode(request.getPassword()))
                .mobile(request.getMobile())
                .enable(true)
                .status(StatusEnum.None.getType())
                .userType(UserTypeEnum.USER.getType())
                .createdAt(now)
                .updatedAt(now)
                .build();
    }
}
