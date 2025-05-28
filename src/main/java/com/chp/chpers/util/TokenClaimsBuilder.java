package com.chp.chpers.util;

import com.chp.chpers.constant.ClaimConstant;
import com.chp.chpers.entity.RoleEntity;
import com.chp.chpers.entity.UserEntity;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TokenClaimsBuilder {

    private final Map<String, Object> claims = new LinkedHashMap<>();

    public static TokenClaimsBuilder builder() {
        return new TokenClaimsBuilder();
    }

    public TokenClaimsBuilder withUser(UserEntity user) {
        claims.put(ClaimConstant.AUTH_USER_ID, user.getId());
        claims.put(ClaimConstant.AUTH_USER_NAME, user.getUsername());

        List<String> roles = user.getRoles().stream()
                .map(RoleEntity::getName)
                .toList();
        claims.put(ClaimConstant.AUTH_USER_ROLES, roles);

        return this;
    }

    public TokenClaimsBuilder withTokenType(String tokenType) {
        claims.put(ClaimConstant.TOKEN_TYPE, tokenType);
        return this;
    }

    public TokenClaimsBuilder withCustomClaim(String key, Object value) {
        claims.put(key, value);
        return this;
    }

    public Map<String, Object> build() {
        return new LinkedHashMap<>(claims);
    }

    public Map<String, Object> buildAccessToken(UserEntity user) {
        return TokenClaimsBuilder.builder()
                .withUser(user)
                .withTokenType(ClaimConstant.ACCESS_TOKEN)
                .build();
    }

    public Map<String, Object> buildRefreshToken(UserEntity user) {
        return TokenClaimsBuilder.builder()
                .withUser(user)
                .withTokenType(ClaimConstant.REFRESH_TOKEN)
                .build();
    }
}