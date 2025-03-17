package com.chp.chpers.util;

import com.chp.chpers.model.CredentialPayload;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class CommonUtils {

    public static Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && authentication.getCredentials() instanceof CredentialPayload payload) {
            return payload.getUserId();
        }

        return null;
    }

    public static String getCurrentUserName() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && authentication.getCredentials() instanceof CredentialPayload payload) {
            return payload.getUsername();
        }

        return null;
    }
}
