package com.chp.chpers.common.handler;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.common.constant.UserStatusEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.auth.AuthDTO;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.UserEntityRepository;
import com.chp.chpers.service.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class JwtSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final JwtService jwtService;
    private final UserEntityRepository userEntityRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${jwt.expiration}")
    private long jwtExpiration;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest req,
                                        HttpServletResponse res,
                                        Authentication auth) throws IOException {
        OAuth2User oauthUser = (OAuth2User) auth.getPrincipal();
        String email    = oauthUser.getAttribute("email");
        String googleId = oauthUser.getName();
        String avatar   = oauthUser.getAttribute("picture");

        // 1. Tìm user, nếu chưa có thì tạo mới
        UserEntity user = userEntityRepository.findByEmail(email)
                .orElseGet(() -> {
                    UserEntity u = new UserEntity();
                    u.setEmail(email);
                    u.setGoogleId(googleId);
                    u.setAvatarUrl(avatar);
                    u.setStatus(UserStatusEnum.INACTIVE);
                    u.setCreatedAt(LocalDateTime.now());
                    u.setIsDeleted(false);
                    return u;
                });

        if (UserStatusEnum.INACTIVE.equals(user.getStatus())) {
            throw new APIException(ErrorEnum.NOT_FOUND,"Tài khoản chưa được kích hoạt.");
        }


        // 2. Sinh token
        String accessToken  = jwtService.generateToken(Map.of(), auth);
        String refreshToken = jwtService.generateRefreshToken(Map.of(), auth);

        // 3. Cập nhật refreshToken và save
        user.setRefreshToken(refreshToken);
        user.setUpdatedAt(LocalDateTime.now());
        userEntityRepository.save(user);

        // 4. Chuẩn bị LoginResponse
        long expiresIn = Instant.now().toEpochMilli() + jwtExpiration;
        AuthDTO.LoginResponse loginResp = new AuthDTO.LoginResponse(accessToken, refreshToken, expiresIn);

        // 5. Build APIResponse qua ResponseEntity, rồi lấy body
        ResponseEntity<APIResponse<AuthDTO.LoginResponse>> respEntity = APIResponse.build(loginResp);
        APIResponse<AuthDTO.LoginResponse> apiResp = respEntity.getBody();

        // 6. Gửi trả client
        res.setStatus(HttpStatus.OK.value());
        res.setContentType("application/json;charset=UTF-8");
        objectMapper.writeValue(res.getWriter(), apiResp);
    }
}
