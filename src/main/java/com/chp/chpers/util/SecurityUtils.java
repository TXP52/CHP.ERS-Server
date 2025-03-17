package com.chp.chpers.util;

import com.chp.chpers.constant.ClaimConstant;
import com.chp.chpers.model.CredentialPayload;
import io.jsonwebtoken.Claims;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

public class SecurityUtils {

    public static Authentication authenticateFromClaimsJWT(Claims claims) {
        final Long userId = claims.get(ClaimConstant.AUTH_USER_ID, Long.class);
        final String name = claims.get(ClaimConstant.AUTH_USER_NAME, String.class);

        List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_USER"));

        final CredentialPayload credentialPayload = CredentialPayload.builder()
                .userId(userId)
                .username(name)
                .build();

        final Authentication auth = new UsernamePasswordAuthenticationToken(name,
                credentialPayload, authorities);
        SecurityContextHolder.getContext().setAuthentication(auth);

        return auth;
    }
}
