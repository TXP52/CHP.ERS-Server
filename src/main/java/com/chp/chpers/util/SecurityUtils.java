package com.chp.chpers.util;

import com.chp.chpers.common.constant.UserStatusEnum;
import com.chp.chpers.config.security.user.UserDetailsImpl;
import com.chp.chpers.constant.ClaimConstant;
import com.chp.chpers.model.CredentialPayload;
import io.jsonwebtoken.Claims;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.ArrayList;
import java.util.List;

public class SecurityUtils {

    public static Authentication authenticateFromClaimsJWT(Claims claims) {
        try {
            String username = claims.get("u_name", String.class);
            Integer userId = claims.get("u_id", Integer.class);
            List<String> roles = claims.get("u_roles", List.class);

            // Tạo authorities từ JWT claims
            List<GrantedAuthority> authorities = new ArrayList<>();

            if (roles != null) {
                for (String role : roles) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + role));

                    // ✅ QUAN TRỌNG: Load permissions từ database theo role
                    // Hoặc hardcode permissions cho ADMIN role
                    if ("ADMIN".equals(role)) {
                        authorities.add(new SimpleGrantedAuthority("ROLE_VIEW"));
                        authorities.add(new SimpleGrantedAuthority("ROLE_MANAGE"));
                        authorities.add(new SimpleGrantedAuthority("PERMISSION_VIEW"));
                        authorities.add(new SimpleGrantedAuthority("PERMISSION_MANAGE"));
                        authorities.add(new SimpleGrantedAuthority("USER_ROLE_VIEW"));
                        authorities.add(new SimpleGrantedAuthority("USER_ROLE_MANAGE"));
                        authorities.add(new SimpleGrantedAuthority("USER_PERMISSION_VIEW"));
                        authorities.add(new SimpleGrantedAuthority("USER_PERMISSION_MANAGE"));
                    }
                }
            }

            UserDetailsImpl userDetails = new UserDetailsImpl(
                    userId,
                    username,
                    username, // email
                    "", // password không cần
                    UserStatusEnum.ACTIVE,
                    authorities
            );

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(userDetails, null, authorities);

            SecurityContextHolder.getContext().setAuthentication(authentication);

            return authentication;

        } catch (Exception e) {
            return null;
        }
    }
}
