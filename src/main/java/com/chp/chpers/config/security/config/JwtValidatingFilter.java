package com.chp.chpers.config.security.config;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.constant.AuthConstant;
import com.chp.chpers.constant.ClaimConstant;
import com.chp.chpers.service.JwtService;
import com.chp.chpers.util.SecurityUtils;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@RequiredArgsConstructor
@Slf4j
public class JwtValidatingFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final SecurityUtils securityUtils;
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        final String headerAuthorization = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (StringUtils.isNotBlank(headerAuthorization) && StringUtils.startsWithIgnoreCase(
                headerAuthorization, AuthConstant.BEARER)) {
            final String jwtToken = headerAuthorization.substring(AuthConstant.BEARER.length());

            try {
                final Claims claims = jwtService.extractAllClaims(jwtToken);

                final String tokenType = claims.get(ClaimConstant.TOKEN_TYPE, String.class);
                if (!ClaimConstant.ACCESS_TOKEN.equals(tokenType)) {
                    filterChain.doFilter(request, response);
                    return;
                }

                securityUtils.authenticateFromJwtClaims(claims);
            } catch (ExpiredJwtException e) {
                log.warn("JWT Token has expired: {}", e.getMessage());
                throw new APIException(ErrorEnum.SESSION_EXPIRED);
            } catch (JwtException e) {
                log.error("JWT validation error: {}", e.getMessage());
                throw new APIException(ErrorEnum.ACCESS_DENIED, "Token không hợp lệ.");
            } catch (Exception e) {
                log.error("An unexpected error occurred during JWT validation", e);
                throw new APIException(ErrorEnum.ACCESS_DENIED);
            }
        }

        filterChain.doFilter(request, response);
    }
}