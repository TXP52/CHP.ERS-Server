package com.chp.chpers.config.security.config;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import com.chp.chpers.constant.AuthConstant;
import com.chp.chpers.constant.ClaimConstant;
import com.chp.chpers.service.JwtService;
import com.chp.chpers.util.SecurityUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@RequiredArgsConstructor
@Slf4j
public class JwtValidatingFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        final String headerAuthorization = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (StringUtils.isNotBlank(headerAuthorization) && StringUtils.startsWithIgnoreCase(
                headerAuthorization, AuthConstant.BEARER)) {
            final String jwtToken = headerAuthorization.substring(AuthConstant.BEARER.length());
            final Claims claims = jwtService.extractClaim(jwtToken, c -> c);

            final String tokenType = claims.get(ClaimConstant.TOKEN_TYPE, String.class);
            if (!ClaimConstant.ACCESS_TOKEN.equals(tokenType)) {
                filterChain.doFilter(request, response);
            }

            SecurityUtils.authenticateFromClaimsJWT(claims);
        }

        filterChain.doFilter(request, response);
    }
}
