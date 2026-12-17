package com.ownly.backend.controller;

import com.ownly.backend.dto.AuthDtos.*;
import com.ownly.backend.model.ActivityLog;
import com.ownly.backend.security.SecurityUtils;
import com.ownly.backend.service.AuditLogService;
import com.ownly.backend.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class AuthController {

    private final AuthService authService;
    private final SecurityUtils securityUtils;
    private final AuditLogService auditLogService;

    public AuthController(AuthService authService, SecurityUtils securityUtils, AuditLogService auditLogService) {
        this.authService = authService;
        this.securityUtils = securityUtils;
        this.auditLogService = auditLogService;
    }

    @PostMapping("/auth/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest req, HttpServletRequest http) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(req, clientIp(http)));
    }

    @PostMapping("/auth/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest req, HttpServletRequest http) {
        return ResponseEntity.ok(authService.login(req, clientIp(http)));
    }

    @PostMapping("/auth/refresh")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshRequest req) {
        return ResponseEntity.ok(authService.refresh(req));
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<Void> logout(@RequestBody(required = false) LogoutRequest req, HttpServletRequest http) {
        authService.logout(securityUtils.currentUserId(), req, clientIp(http));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/auth/forgot-password")
    public ResponseEntity<MessageResponse> forgotPassword(@Valid @RequestBody ForgotPasswordRequest req, HttpServletRequest http) {
        return ResponseEntity.ok(authService.forgotPassword(req, clientIp(http)));
    }

    @PostMapping("/auth/reset-password")
    public ResponseEntity<MessageResponse> resetPassword(@Valid @RequestBody ResetPasswordRequest req, HttpServletRequest http) {
        authService.resetPassword(req, clientIp(http));
        return ResponseEntity.ok(new MessageResponse("Password has been reset successfully.", null));
    }

    @PostMapping("/auth/change-password")
    public ResponseEntity<MessageResponse> changePassword(@Valid @RequestBody ChangePasswordRequest req, HttpServletRequest http) {
        authService.changePassword(securityUtils.currentUserId(), req, clientIp(http));
        return ResponseEntity.ok(new MessageResponse("Password changed successfully.", null));
    }

    @PostMapping("/auth/reauthenticate")
    public ResponseEntity<ReauthResponse> reauthenticate(@Valid @RequestBody ReauthRequest req) {
        return ResponseEntity.ok(authService.reauthenticate(securityUtils.currentUserId(), req));
    }

    @GetMapping("/account/profile")
    public ResponseEntity<UserProfileResponse> getProfile() {
        return ResponseEntity.ok(authService.getProfile(securityUtils.currentUserId()));
    }

    @PutMapping("/account/profile")
    public ResponseEntity<UserProfileResponse> updateProfile(@Valid @RequestBody UpdateProfileRequest req, HttpServletRequest http) {
        return ResponseEntity.ok(authService.updateProfile(securityUtils.currentUserId(), req, clientIp(http)));
    }

    @GetMapping("/account/activity")
    public ResponseEntity<Page<ActivityLog>> activityLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ResponseEntity.ok(auditLogService.listForUser(
                securityUtils.currentUserId(), PageRequest.of(Math.max(page, 0), safeSize)));
    }

    @DeleteMapping("/account")
    public ResponseEntity<Void> deleteAccount(@RequestHeader(value = "X-Reauth-Token", required = false) String reauthToken) {
        String userId = securityUtils.currentUserId();
        securityUtils.requireValidReauthToken(reauthToken, userId);
        authService.deleteAccount(userId);
        return ResponseEntity.noContent().build();
    }

    private String clientIp(HttpServletRequest req) {
        String xff = req.getHeader("X-Forwarded-For");
        return (xff != null && !xff.isBlank()) ? xff.split(",")[0].trim() : req.getRemoteAddr();
    }
}
