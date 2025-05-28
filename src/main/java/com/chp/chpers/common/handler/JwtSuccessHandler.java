package com.chp.chpers.common.handler;

import com.chp.chpers.common.constant.UserStatusEnum;
import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.util.CommonUtil;
import com.chp.chpers.constant.ClaimConstant;
import com.chp.chpers.dto.auth.AuthDTO;
import com.chp.chpers.entity.RoleEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.UserEntityRepository;
import com.chp.chpers.service.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class JwtSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final JwtService jwtService;
    private final UserEntityRepository userRepo;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${jwt.expiration}")
    private String jwtExpiration;          // e.g. "15m"
    @Value("${jwt.refresh.expiration}")
    private String jwtRefreshExpiration;   // e.g. "7d"

    @Override
    @Transactional
    public void onAuthenticationSuccess(HttpServletRequest req,
                                        HttpServletResponse res,
                                        Authentication auth) throws IOException {

        OAuth2User oauthUser = (OAuth2User) auth.getPrincipal();
        String email    = oauthUser.getAttribute("email");
        String googleId = oauthUser.getName();
        String avatar   = oauthUser.getAttribute("picture");

        // 1. Tìm hoặc tạo UserEntity
        UserEntity user = userRepo.findByEmailWithUserInfo(email)
                .orElseGet(() -> {
                    var u = new UserEntity();
                    u.setEmail(email);
                    u.setGoogleId(googleId);
                    u.setAvatarUrl(avatar);
                    u.setStatus(UserStatusEnum.INACTIVE);
                    u.setCreatedAt(LocalDateTime.now());
                    u.setIsDeleted(false);
                    return userRepo.save(u);
                });

        // 2. Kiểm tra trạng thái
        if (UserStatusEnum.INACTIVE.equals(user.getStatus())) {
            writeError(res, HttpStatus.FORBIDDEN,
                    "Tài khoản chưa kích hoạt");
            return;
        }
        if (Boolean.TRUE.equals(user.getIsDeleted())) {
            writeError(res, HttpStatus.FORBIDDEN,
                    "Tài khoản bị khóa");
            return;
        }

        // 3. Chuẩn bị claims chỉ chứa userId + roles
        List<String> roles = user.getRoles().stream()
                .map(RoleEntity::getName)
                .toList();

        Map<String,Object> baseClaims = new LinkedHashMap<>();
        baseClaims.put(ClaimConstant.AUTH_USER_ID,   user.getId());
        baseClaims.put(ClaimConstant.AUTH_USER_ROLES, roles);
        baseClaims.put(ClaimConstant.TOKEN_TYPE, ClaimConstant.ACCESS_TOKEN);

        // 4. Sinh access & refresh token
        String subject = user.getUsername();
        String accessToken  = jwtService.generateAccessToken(subject, baseClaims);

        var refreshClaims = new LinkedHashMap<>(baseClaims);
        refreshClaims.put(ClaimConstant.TOKEN_TYPE, ClaimConstant.REFRESH_TOKEN);
        String refreshToken = jwtService.generateRefreshToken(subject, refreshClaims);

        // 5. Lưu refresh token vào DB
        user.setRefreshToken(refreshToken);
        user.setUpdatedAt(LocalDateTime.now());
        userRepo.save(user);

        // 6. Trả payload về client
        AuthDTO.LoginResponse data = new AuthDTO.LoginResponse(
                accessToken,
                refreshToken,
                CommonUtil.parseDuration(jwtExpiration),     // millis
                user.getId(),
                user.getEmail(),
                subject,
                CommonUtil.generateFullName(user.getUserInfo()),
                avatar
        );

        APIResponse<AuthDTO.LoginResponse> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Đăng nhập thành công");
        resp.setHttpStatus(HttpStatus.OK.value());
        resp.setData(data);

        res.setStatus(HttpStatus.OK.value());
        res.setContentType("application/json;charset=UTF-8");
        objectMapper.writeValue(res.getWriter(), resp);
    }

    private void writeError(HttpServletResponse res,
                            HttpStatus status,
                            String message) throws IOException {
        APIResponse<String> err = new APIResponse<>();
        err.setSuccess(false);
        err.setMessage(message);
        err.setHttpStatus(status.value());
        res.setStatus(status.value());
        res.setContentType("application/json;charset=UTF-8");
        objectMapper.writeValue(res.getWriter(), err);
    }
}
