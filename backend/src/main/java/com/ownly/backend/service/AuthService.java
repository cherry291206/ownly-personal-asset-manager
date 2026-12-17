package com.ownly.backend.service;

import com.ownly.backend.config.AppProperties;
import com.ownly.backend.dto.AuthDtos.*;
import com.ownly.backend.exception.ApiException;
import com.ownly.backend.model.RefreshToken;
import com.ownly.backend.model.User;
import com.ownly.backend.model.UserProfile;
import com.ownly.backend.repository.*;
import com.ownly.backend.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private final SecureRandom secureRandom = new SecureRandom();

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AssetRepository assetRepository;
    private final AssetDocumentRepository assetDocumentRepository;
    private final PersonalDocumentRepository personalDocumentRepository;
    private final WarrantyRepository warrantyRepository;
    private final InsurancePolicyRepository insurancePolicyRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final ValuationHistoryRepository valuationHistoryRepository;
    private final OwnershipHistoryRepository ownershipHistoryRepository;
    private final ReminderRepository reminderRepository;
    private final AppNotificationRepository appNotificationRepository;
    private final ActivityLogRepository activityLogRepository;
    private final GridFsTemplate gridFsTemplate;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AppProperties props;
    private final AuditLogService auditLogService;
    private final JavaMailSender mailSender;

    public AuthService(
            UserRepository userRepository,
            UserProfileRepository userProfileRepository,
            RefreshTokenRepository refreshTokenRepository,
            AssetRepository assetRepository,
            AssetDocumentRepository assetDocumentRepository,
            PersonalDocumentRepository personalDocumentRepository,
            WarrantyRepository warrantyRepository,
            InsurancePolicyRepository insurancePolicyRepository,
            MaintenanceRecordRepository maintenanceRecordRepository,
            ValuationHistoryRepository valuationHistoryRepository,
            OwnershipHistoryRepository ownershipHistoryRepository,
            ReminderRepository reminderRepository,
            AppNotificationRepository appNotificationRepository,
            ActivityLogRepository activityLogRepository,
            GridFsTemplate gridFsTemplate,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AppProperties props,
            AuditLogService auditLogService,
            ObjectProvider<JavaMailSender> mailSenderProvider
    ) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.assetRepository = assetRepository;
        this.assetDocumentRepository = assetDocumentRepository;
        this.personalDocumentRepository = personalDocumentRepository;
        this.warrantyRepository = warrantyRepository;
        this.insurancePolicyRepository = insurancePolicyRepository;
        this.maintenanceRecordRepository = maintenanceRecordRepository;
        this.valuationHistoryRepository = valuationHistoryRepository;
        this.ownershipHistoryRepository = ownershipHistoryRepository;
        this.reminderRepository = reminderRepository;
        this.appNotificationRepository = appNotificationRepository;
        this.activityLogRepository = activityLogRepository;
        this.gridFsTemplate = gridFsTemplate;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.props = props;
        this.auditLogService = auditLogService;
        this.mailSender = mailSenderProvider.getIfAvailable();
    }

    public AuthResponse register(RegisterRequest req, String ip) {
        if (!req.password().equals(req.confirmPassword())) {
            throw ApiException.badRequest("Password and confirm password do not match");
        }
        String normalizedEmail = req.email().trim().toLowerCase();
        String normalizedUsername = req.username().trim();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw ApiException.conflict("An account with this email already exists");
        }
        if (userRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            throw ApiException.conflict("This username is already taken");
        }

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setUsername(normalizedUsername);
        user.setEmail(normalizedEmail);
        user.setPhoneNumber(trimToNull(req.phoneNumber()));
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setAcceptedTerms(true);
        user.setAcceptedTermsAt(Instant.now());
        user.setRoles(List.of("ROLE_USER"));
        user = userRepository.save(user);

        UserProfile profile = new UserProfile();
        profile.setUserId(user.getId());
        profile = userProfileRepository.save(profile);

        auditLogService.record(user.getId(), "USER_REGISTERED", "USER", user.getId(),
                "Registered new account", ip);

        return issueSession(user, profile, req.rememberMe(), req.deviceLabel());
    }

    public AuthResponse login(LoginRequest req, String ip) {
        String id = req.identifier().trim();
        User user = userRepository.findByEmailIgnoreCase(id)
                .or(() -> userRepository.findByUsernameIgnoreCase(id))
                .orElseThrow(() -> ApiException.unauthorized("Invalid credentials"));

        if (!user.isActive()) {
            throw ApiException.forbidden("Account is deactivated");
        }
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(Instant.now())) {
            throw ApiException.forbidden("Account temporarily locked due to failed login attempts. Try again later.");
        }

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= props.getSecurity().getMaxFailedLoginAttempts()) {
                user.setLockedUntil(Instant.now().plus(props.getSecurity().getLockoutMinutes(), ChronoUnit.MINUTES));
            }
            user.setUpdatedAt(Instant.now());
            userRepository.save(user);
            throw ApiException.unauthorized("Invalid credentials");
        }

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);

        UserProfile profile = userProfileRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    UserProfile p = new UserProfile();
                    p.setUserId(user.getId());
                    return userProfileRepository.save(p);
                });

        auditLogService.record(user.getId(), "USER_LOGIN", "USER", user.getId(),
                "Logged in successfully", ip);

        return issueSession(user, profile, req.rememberMe(), req.deviceLabel());
    }

    public AuthResponse refresh(RefreshRequest req) {
        String hash = jwtService.sha256Hex(req.refreshToken());
        RefreshToken stored = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> ApiException.unauthorized("Invalid refresh token"));

        if (stored.isRevoked() || stored.getExpiresAt().isBefore(Instant.now())) {
            throw ApiException.unauthorized("Refresh token expired or revoked");
        }

        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        User user = userRepository.findById(stored.getUserId())
                .orElseThrow(() -> ApiException.unauthorized("Account not found"));
        UserProfile profile = userProfileRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    UserProfile p = new UserProfile();
                    p.setUserId(user.getId());
                    return userProfileRepository.save(p);
                });

        return issueSession(user, profile, stored.isRememberMe(), stored.getDeviceLabel());
    }

    public void logout(String userId, LogoutRequest req, String ip) {
        if (req != null && req.refreshToken() != null && !req.refreshToken().isBlank()) {
            String hash = jwtService.sha256Hex(req.refreshToken());
            refreshTokenRepository.findByTokenHash(hash).ifPresent(token -> {
                if (userId.equals(token.getUserId())) {
                    token.setRevoked(true);
                    refreshTokenRepository.save(token);
                }
            });
        } else {
            List<RefreshToken> tokens = refreshTokenRepository.findAllByUserIdAndRevokedFalse(userId);
            tokens.forEach(t -> t.setRevoked(true));
            refreshTokenRepository.saveAll(tokens);
        }
        auditLogService.record(userId, "USER_LOGOUT", "USER", userId, "Logged out of session", ip);
    }

    public MessageResponse forgotPassword(ForgotPasswordRequest req, String ip) {
        User user = userRepository.findByEmailIgnoreCase(req.email().trim()).orElse(null);
        String devCode = null;
        if (user != null && user.isActive()) {
            String code = String.format("%06d", secureRandom.nextInt(1_000_000));
            user.setPasswordResetCodeHash(passwordEncoder.encode(code));
            user.setPasswordResetExpiresAt(Instant.now().plus(15, ChronoUnit.MINUTES));
            user.setUpdatedAt(Instant.now());
            userRepository.save(user);

            if (props.getMail().isEnabled() && mailSender != null) {
                try {
                    SimpleMailMessage mail = new SimpleMailMessage();
                    mail.setFrom(props.getMail().getFrom());
                    mail.setTo(user.getEmail());
                    mail.setSubject("OWNLY Password Reset Code");
                    mail.setText("Your OWNLY password reset verification code is: " + code +
                            "\n\nThis code expires in 15 minutes. If you did not request this, please ignore this email.");
                    mailSender.send(mail);
                } catch (Exception ex) {
                    log.warn("Failed to send password reset email: {}", ex.getMessage());
                }
            } else {
                log.info("Password reset requested for userId={} (SMTP disabled; configure OWNLY_MAIL_ENABLED=true for email delivery)", user.getId());
            }

            if (props.getSecurity().isDevReturnResetCode()) {
                devCode = code;
            }
            auditLogService.record(user.getId(), "PASSWORD_RESET_REQUESTED", "USER", user.getId(),
                    "Password reset verification code issued", ip);
        }
        return new MessageResponse(
                "If an account exists for that email, a password reset code has been issued.",
                devCode
        );
    }

    public void resetPassword(ResetPasswordRequest req, String ip) {
        if (!req.newPassword().equals(req.confirmPassword())) {
            throw ApiException.badRequest("New password and confirm password do not match");
        }
        User user = userRepository.findByEmailIgnoreCase(req.email().trim())
                .orElseThrow(() -> ApiException.badRequest("Invalid reset request"));
        if (user.getPasswordResetCodeHash() == null
                || user.getPasswordResetExpiresAt() == null
                || user.getPasswordResetExpiresAt().isBefore(Instant.now())
                || !passwordEncoder.matches(req.resetCode().trim(), user.getPasswordResetCodeHash())) {
            throw ApiException.badRequest("Invalid or expired reset code");
        }

        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        user.setPasswordResetCodeHash(null);
        user.setPasswordResetExpiresAt(null);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);

        revokeAllRefreshTokens(user.getId());
        auditLogService.record(user.getId(), "PASSWORD_RESET_COMPLETED", "USER", user.getId(),
                "Password reset completed", ip);
    }

    public void changePassword(String userId, ChangePasswordRequest req, String ip) {
        if (!req.newPassword().equals(req.confirmPassword())) {
            throw ApiException.badRequest("New password and confirm password do not match");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw ApiException.unauthorized("Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);

        revokeAllRefreshTokens(userId);
        auditLogService.record(userId, "PASSWORD_CHANGED", "USER", userId,
                "Password changed and active refresh tokens revoked", ip);
    }

    public ReauthResponse reauthenticate(String userId, ReauthRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized("Invalid password");
        }
        String token = jwtService.generateReauthToken(userId);
        return new ReauthResponse(token, props.getJwt().getReauthTokenMinutes() * 60);
    }

    public UserProfileResponse getProfile(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        UserProfile profile = userProfileRepository.findByUserId(userId)
                .orElseGet(() -> {
                    UserProfile p = new UserProfile();
                    p.setUserId(userId);
                    return userProfileRepository.save(p);
                });
        return toProfileResponse(user, profile);
    }

    public UserProfileResponse updateProfile(String userId, UpdateProfileRequest req, String ip) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        UserProfile profile = userProfileRepository.findByUserId(userId)
                .orElseGet(() -> {
                    UserProfile p = new UserProfile();
                    p.setUserId(userId);
                    return p;
                });

        user.setFullName(req.fullName().trim());
        user.setPhoneNumber(trimToNull(req.phoneNumber()));
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);

        if (req.currency() != null && !req.currency().isBlank()) {
            profile.setCurrency(req.currency().trim().toUpperCase());
        }
        if (req.preferredTheme() != null && !req.preferredTheme().isBlank()) {
            profile.setPreferredTheme(req.preferredTheme().trim().toUpperCase());
        }
        if (req.notificationLeadDays() != null && req.notificationLeadDays() >= 1 && req.notificationLeadDays() <= 365) {
            profile.setNotificationLeadDays(req.notificationLeadDays());
        }
        if (req.biometricLockEnabled() != null) {
            profile.setBiometricLockEnabled(req.biometricLockEnabled());
        }
        profile.setAddressSummary(trimToNull(req.addressSummary()));
        profile.setEmergencyContactName(trimToNull(req.emergencyContactName()));
        profile.setUpdatedAt(Instant.now());
        userProfileRepository.save(profile);

        auditLogService.record(userId, "PROFILE_UPDATED", "USER_PROFILE", profile.getId(),
                "Updated profile and preferences", ip);
        return toProfileResponse(user, profile);
    }

    public void deleteAccount(String userId) {
        gridFsTemplate.delete(new Query(Criteria.where("metadata.userId").is(userId)));
        refreshTokenRepository.deleteByUserId(userId);
        assetDocumentRepository.deleteByUserId(userId);
        personalDocumentRepository.deleteByUserId(userId);
        warrantyRepository.deleteByUserId(userId);
        insurancePolicyRepository.deleteByUserId(userId);
        maintenanceRecordRepository.deleteByUserId(userId);
        valuationHistoryRepository.deleteByUserId(userId);
        ownershipHistoryRepository.deleteByUserId(userId);
        reminderRepository.deleteByUserId(userId);
        appNotificationRepository.deleteByUserId(userId);
        activityLogRepository.deleteByUserId(userId);
        assetRepository.deleteByUserId(userId);
        userProfileRepository.deleteByUserId(userId);
        userRepository.deleteById(userId);
    }

    private AuthResponse issueSession(User user, UserProfile profile, boolean rememberMe, String deviceLabel) {
        String accessToken = jwtService.generateAccessToken(
                user.getId(), user.getUsername(), user.getEmail(), user.getRoles());
        String rawRefresh = jwtService.generateOpaqueRefreshToken();
        long days = rememberMe
                ? props.getJwt().getRememberRefreshTokenDays()
                : props.getJwt().getRefreshTokenDays();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUserId(user.getId());
        refreshToken.setTokenHash(jwtService.sha256Hex(rawRefresh));
        refreshToken.setDeviceLabel(trimToNull(deviceLabel));
        refreshToken.setRememberMe(rememberMe);
        refreshToken.setExpiresAt(Instant.now().plus(days, ChronoUnit.DAYS));
        refreshTokenRepository.save(refreshToken);

        return new AuthResponse(
                accessToken,
                rawRefresh,
                props.getJwt().getAccessTokenMinutes() * 60,
                toProfileResponse(user, profile)
        );
    }

    private void revokeAllRefreshTokens(String userId) {
        List<RefreshToken> active = refreshTokenRepository.findAllByUserIdAndRevokedFalse(userId);
        active.forEach(t -> t.setRevoked(true));
        refreshTokenRepository.saveAll(active);
    }

    private UserProfileResponse toProfileResponse(User user, UserProfile profile) {
        return new UserProfileResponse(
                user.getId(),
                user.getFullName(),
                user.getUsername(),
                user.getEmail(),
                user.getPhoneNumber(),
                profile.getCurrency(),
                profile.getPreferredTheme(),
                profile.getNotificationLeadDays(),
                profile.isBiometricLockEnabled(),
                profile.getAddressSummary(),
                profile.getEmergencyContactName(),
                user.getCreatedAt()
        );
    }

    private String trimToNull(String val) {
        if (val == null) return null;
        String trimmed = val.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
