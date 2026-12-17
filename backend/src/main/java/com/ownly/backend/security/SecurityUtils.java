package com.ownly.backend.security;

import com.ownly.backend.exception.ApiException;
import io.jsonwebtoken.Claims;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class SecurityUtils {

    private final JwtService jwtService;

    public SecurityUtils(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    public UserPrincipal currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserPrincipal principal)) {
            throw ApiException.unauthorized("Authentication required");
        }
        return principal;
    }

    public String currentUserId() {
        return currentUser().userId();
    }

    public void requireValidReauthToken(String reauthHeader, String expectedUserId) {
        if (reauthHeader == null || reauthHeader.isBlank()) {
            throw ApiException.forbidden("Re-authentication required for this sensitive operation");
        }
        try {
            Claims claims = jwtService.parseAndVerify(reauthHeader.trim(), JwtService.SCOPE_REAUTH);
            if (!expectedUserId.equals(claims.getSubject())) {
                throw ApiException.forbidden("Invalid re-authentication token");
            }
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw ApiException.forbidden("Re-authentication token expired or invalid");
        }
    }
}
