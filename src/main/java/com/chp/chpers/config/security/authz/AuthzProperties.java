package com.chp.chpers.config.security.authz;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@ConfigurationProperties(prefix = "authz")
@Component
@Data
public class AuthzProperties {
    private boolean enableHierarchicalPermissions = true;
    private boolean enableCaching = true;
    private int cacheTimeToLiveSeconds = 300;
    private boolean strictMode = false;
    private boolean enableDenialPermissions = true;
    private boolean enableAuditing = true;
}