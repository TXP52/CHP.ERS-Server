package com.chp.chpers.common.handler;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.common.constant.UserStatusEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.util.CommonUtil;
import com.chp.chpers.dto.auth.AuthDTO;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.UserEntityRepository;
import com.chp.chpers.service.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
// Bỏ import jakarta.servlet.http.Cookie;
// Bỏ import org.springframework.http.HttpHeaders;
// Bỏ import org.springframework.http.ResponseCookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value; // Đảm bảo import này tồn tại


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
    @Transactional
    public void onAuthenticationSuccess(HttpServletRequest req,
                                        HttpServletResponse res,
                                        Authentication auth) throws IOException {
        OAuth2User oauthUser = (OAuth2User) auth.getPrincipal();
        String email    = oauthUser.getAttribute("email");
        String googleId = oauthUser.getName();
        String avatar   = oauthUser.getAttribute("picture");

        // 1. Tìm user, nếu chưa có thì tạo mới
        UserEntity user = userEntityRepository.findByEmailWithUserInfo(email)
                .orElseGet(() -> {
                    UserEntity u = new UserEntity();
                    u.setEmail(email);
                    u.setGoogleId(googleId);
                    u.setAvatarUrl(avatar);
                    u.setStatus(UserStatusEnum.INACTIVE); // Mặc định là INACTIVE, cần admin kích hoạt
                    u.setCreatedAt(LocalDateTime.now());
                    u.setIsDeleted(false);
                    return userEntityRepository.save(u);
                });

        // Kiểm tra trạng thái của user
        if (UserStatusEnum.INACTIVE.equals(user.getStatus())) {
            APIResponse<String> errorResponse = new APIResponse<>(); // Giữ nguyên kiểu String cho thông báo lỗi
            errorResponse.setSuccess(false);
            errorResponse.setMessage("Tài khoản chưa được kích hoạt. Vui lòng liên hệ quản trị viên để được hỗ trợ.");
            errorResponse.setHttpStatus(HttpStatus.FORBIDDEN.value());
            res.setStatus(HttpStatus.FORBIDDEN.value());
            res.setContentType("application/json;charset=UTF-8");
            objectMapper.writeValue(res.getWriter(), errorResponse);
            return;
        }
        if (Boolean.TRUE.equals(user.getIsDeleted())) {
            APIResponse<String> errorResponse = new APIResponse<>();
            errorResponse.setSuccess(false);
            errorResponse.setMessage("Tài khoản đã bị khóa.");
            errorResponse.setHttpStatus(HttpStatus.FORBIDDEN.value());
            res.setStatus(HttpStatus.FORBIDDEN.value());
            res.setContentType("application/json;charset=UTF-8");
            objectMapper.writeValue(res.getWriter(), errorResponse);
            return;
        }


        // 2. Sinh token
        String accessToken  = jwtService.generateToken(Map.of(), auth);
        String refreshToken = jwtService.generateRefreshToken(Map.of(), auth);

        // 3. Cập nhật refreshToken và save
        user.setRefreshToken(refreshToken);
        user.setUpdatedAt(LocalDateTime.now());
        userEntityRepository.save(user);


        // 4. Chuẩn bị dữ liệu trả về cho client
        AuthDTO.LoginResponse loginResponseData = new AuthDTO.LoginResponse(
                accessToken,
                refreshToken,
                jwtExpiration, // Thời gian hết hạn của access token
                user.getId(),
                user.getEmail(),
                user.getUsername(),
                CommonUtil.generateFullName(user.getUserInfo()),
                user.getAvatarUrl()
        );

        // 5. Trả về thông báo thành công cùng với dữ liệu token và user
        APIResponse<AuthDTO.LoginResponse> successResponse = new APIResponse<>();
        successResponse.setSuccess(true);
        successResponse.setMessage("Đăng nhập thành công");
        successResponse.setHttpStatus(HttpStatus.OK.value());
        successResponse.setData(loginResponseData); // Gắn dữ liệu vào APIResponse

        res.setStatus(HttpStatus.OK.value());
        res.setContentType("application/json;charset=UTF-8");
        objectMapper.writeValue(res.getWriter(), successResponse);
    }
}