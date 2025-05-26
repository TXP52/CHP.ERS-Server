package com.chp.chpers.common.handler;

import com.chp.chpers.common.constant.UserStatusEnum;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.UserEntityRepository;
import com.chp.chpers.service.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class JwtSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final JwtService jwtService;
    private final UserEntityRepository userEntityRepository;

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

        // 2. Sinh token
        String accessToken  = jwtService.generateToken(Map.of(), auth);
        String refreshToken = jwtService.generateRefreshToken(Map.of(), auth);

        // 3. Cập nhật các trường còn thiếu và save
        user.setRefreshToken(refreshToken);
        user.setUpdatedAt(LocalDateTime.now());
        userEntityRepository.save(user);

        // 4. Trả JSON cho client
        long expiresIn = System.currentTimeMillis() + jwtExpiration;
        res.setContentType("application/json;charset=UTF-8");
        new ObjectMapper().writeValue(res.getWriter(), Map.of(
                "accessToken",  accessToken,
                "refreshToken", refreshToken,
                "expiresIn",    expiresIn
        ));
    }
}
