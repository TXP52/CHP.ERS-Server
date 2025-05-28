package com.chp.chpers.config.security.config;

import java.util.Arrays;
import java.util.List;

import com.chp.chpers.service.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;

@Configuration
@RequiredArgsConstructor
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final InternalAuthEntryPoint internalAuthEntryPoint;
    private final AuthenticationProvider authenticationProvider;
    private final JwtService jwtService;

    private final AuthenticationSuccessHandler jwtSuccessHandler;

    private static final String[] AUTH_WHITELIST = {
            "/public/**",
            "/actuator/**",
            "/auth/**",
            "/oauth2/**",
            "/login/oauth2/**"
    };

    private static final String[] SWAGGER_WHITELIST = {
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/webjars/swagger-ui/**"

    };



    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        http.cors(corsConfigurer -> corsConfigurer.configurationSource(request -> {
            CorsConfiguration configuration = new CorsConfiguration();
            configuration.setAllowedOriginPatterns(List.of("http://localhost:3000","http://localhost:8080", "https://springboot-app-564382984534.asia-southeast1.run.app", "https://client-capstone-git-main-hungba9b2003s-projects.vercel.app"));
            configuration.setAllowedHeaders(
                    Arrays.asList("Accept", "Content-Type", "Authorization"));
            configuration.setAllowedMethods(
                    Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "HEAD"));
            configuration.setAllowCredentials(true);
            return configuration;
        }));

        http.httpBasic(AbstractHttpConfigurer::disable);
        http.formLogin(AbstractHttpConfigurer::disable);
        http.csrf(AbstractHttpConfigurer::disable);
        http.logout(AbstractHttpConfigurer::disable);

        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(SWAGGER_WHITELIST).permitAll()
                        .requestMatchers(AUTH_WHITELIST).permitAll()
                        .requestMatchers("/authz/**").authenticated()
                        .anyRequest().authenticated()
                )
                // ✅ THÊM DÒNG NÀY:
                .addFilterBefore(new JwtValidatingFilter(jwtService), UsernamePasswordAuthenticationFilter.class)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)) // ✅ THÊM STATELESS
                .oauth2Login(oauth -> oauth
                        .successHandler(jwtSuccessHandler)
                )
                .exceptionHandling(ex -> ex.authenticationEntryPoint(internalAuthEntryPoint));

        return http.build();
    }
}