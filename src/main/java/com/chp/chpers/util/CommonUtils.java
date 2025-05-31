package com.chp.chpers.util;

import com.chp.chpers.config.security.user.UserDetailsImpl;
import com.chp.chpers.model.CredentialPayload;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class CommonUtils {

    public static Integer getCurrentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return null;

        Object principal = auth.getPrincipal();

        if (principal instanceof UserDetailsImpl u) {
            return u.getId();
        }
        // Nếu principal chỉ là username (String)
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
