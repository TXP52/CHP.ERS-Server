package com.chp.chpers.config.security.config;



import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.*;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(title = "CHP-ERS API", version = "v1"),
        security = {
                @SecurityRequirement(name = "bearer-jwt")
        }
)
@SecurityScheme(
        name = "bearer-jwt",
        description = "Nhập Access-Token (JWT) vào đây",
        scheme = "bearer",
        type = SecuritySchemeType.HTTP,
        bearerFormat = "JWT",
        in = SecuritySchemeIn.HEADER)
@SecurityScheme(
        name = "google-oauth",
        type = SecuritySchemeType.OAUTH2,
        flows = @OAuthFlows( authorizationCode =
        @OAuthFlow(
                authorizationUrl = "https://accounts.google.com/o/oauth2/v2/auth",
                tokenUrl         = "https://oauth2.googleapis.com/token")))

public class OpenApiConfig {
}

