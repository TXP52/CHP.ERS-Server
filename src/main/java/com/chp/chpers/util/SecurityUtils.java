package com.chp.chpers.util;

import com.chp.chpers.config.security.user.UserDetailsImpl;
import com.chp.chpers.constant.ClaimConstant;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class SecurityUtils {

    /**
     * Tạo authentication từ JWT claims và set vào SecurityContext
     */
    public void authenticateFromJwtClaims(Claims claims) {
        Integer userId = claims.get(ClaimConstant.AUTH_USER_ID, Integer.class);
        String username = claims.get(ClaimConstant.AUTH_USER_NAME, String.class);
        @SuppressWarnings("unchecked")
        List<String> roles = claims.get(ClaimConstant.AUTH_USER_ROLES, List.class);

        if (userId == null || username == null) {
            throw new IllegalArgumentException("Invalid JWT claims: missing userId or username");
        }

        // Build granted authorities from roles
        var authorities = roles == null
                ? List.<String>of()
                : roles.stream()
                .map(r -> r.startsWith("ROLE_") ? r : "ROLE_" + r)
                .collect(Collectors.toList());

        // Create UserDetailsImpl
        UserDetailsImpl userDetails = UserDetailsImpl.builder()
                .id(userId)
                .username(username)
                .authorities(
                        authorities.stream()
                                .map(SimpleGrantedAuthority::new)
                                .collect(Collectors.toList())
                )
                .build();

        // Set Authentication
        var auth = new UsernamePasswordAuthenticationToken(
                userDetails, null, userDetails.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    /**
     * Clear authentication từ SecurityContext
     */
    public void clearAuthentication() {
        SecurityContextHolder.getContext().setAuthentication(null);
    }

    /**
     * Validate JWT claims có đúng format không
     */
    public boolean isValidJwtClaims(Claims claims) {
        if (claims == null) return false;

        Integer userId = claims.get(ClaimConstant.AUTH_USER_ID, Integer.class);
        String username = claims.get(ClaimConstant.AUTH_USER_NAME, String.class);
        String tokenType = claims.get(ClaimConstant.TOKEN_TYPE, String.class);

        return userId != null && username != null && tokenType != null;
    }
}