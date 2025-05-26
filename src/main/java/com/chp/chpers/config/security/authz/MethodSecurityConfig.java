package com.chp.chpers.config.security.authz;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.expression.method.DefaultMethodSecurityExpressionHandler;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.access.expression.method.MethodSecurityExpressionHandler;

@Configuration
@EnableMethodSecurity   // bật @PreAuthorize / @PostAuthorize / @Secured / @RolesAllowed
@RequiredArgsConstructor
public class MethodSecurityConfig {

    private final AuthzPermissionEvaluator evaluator;

    @Bean
    MethodSecurityExpressionHandler methodSecurityExpressionHandler() {
        DefaultMethodSecurityExpressionHandler h = new DefaultMethodSecurityExpressionHandler();
        h.setPermissionEvaluator(evaluator);
        return h;
    }
}
