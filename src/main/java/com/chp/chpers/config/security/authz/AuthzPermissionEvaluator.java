package com.chp.chpers.config.security.authz;

import com.chp.chpers.repository.UserEntityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.PermissionEvaluator;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Component;

import java.io.Serializable;

@Component
@RequiredArgsConstructor
public class AuthzPermissionEvaluator implements PermissionEvaluator {

    private final UserEntityRepository userRepo;

    @Override
    public boolean hasPermission(Authentication auth,
                                 Object targetDomainObject,
                                 Object permission) {
        if (auth == null || permission == null) return false;
        String permName = permission.toString();

        OAuth2User principal = (OAuth2User) auth.getPrincipal();
        String email = principal.getAttribute("email");

        return userRepo.findByEmail(email).map(user ->
                // trực tiếp
                user.getUserPermissions().stream()
                        .anyMatch(up -> up.getPermission().getName().equals(permName))
                        ||
                        // qua role
                        user.getRoles().stream()
                                .flatMap(r -> r.getPermissions().stream())
                                .anyMatch(p -> p.getName().equals(permName))
        ).orElse(false);
    }

    @Override public boolean hasPermission(Authentication a,
                                           Serializable b,String c,Object d){return false;}
}
