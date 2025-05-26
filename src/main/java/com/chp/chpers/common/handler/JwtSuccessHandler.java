package com.chp.chpers.common.handler;

import com.chp.chpers.constant.ClaimConstant;
import com.chp.chpers.service.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class JwtSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final JwtService jwtService;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest req,
                                        HttpServletResponse res,
                                        Authentication authentication) throws IOException {

        List<String> roles = authentication.getAuthorities()
                .stream().map(GrantedAuthority::getAuthority)
                .toList();

        Map<String,Object> claims = Map.of(
                ClaimConstant.AUTH_USER_NAME, authentication.getName(),
                ClaimConstant.AUTH_USER_ROLES, roles,
                ClaimConstant.TOKEN_TYPE, ClaimConstant.ACCESS_TOKEN);

        String access = jwtService.generateToken(claims, authentication);

        // Vì client SPA, trả JSON
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write(new ObjectMapper().writeValueAsString(
                Map.of("accessToken", access,
                        "expiresIn", System.currentTimeMillis() + 3600_000)));
    }
}

