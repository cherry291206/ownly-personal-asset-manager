package com.ownly.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ownly")
public class AppProperties {

    private Jwt jwt = new Jwt();
    private Security security = new Security();
    private Storage storage = new Storage();
    private Mail mail = new Mail();

    public static class Jwt {
        private String secret;
        private long accessTokenMinutes = 15;
        private long refreshTokenDays = 1;
        private long rememberRefreshTokenDays = 30;
        private long reauthTokenMinutes = 5;

        public String getSecret() { return secret; }
        public void setSecret(String secret) { this.secret = secret; }
        public long getAccessTokenMinutes() { return accessTokenMinutes; }
        public void setAccessTokenMinutes(long accessTokenMinutes) { this.accessTokenMinutes = accessTokenMinutes; }
        public long getRefreshTokenDays() { return refreshTokenDays; }
        public void setRefreshTokenDays(long refreshTokenDays) { this.refreshTokenDays = refreshTokenDays; }
        public long getRememberRefreshTokenDays() { return rememberRefreshTokenDays; }
        public void setRememberRefreshTokenDays(long rememberRefreshTokenDays) { this.rememberRefreshTokenDays = rememberRefreshTokenDays; }
        public long getReauthTokenMinutes() { return reauthTokenMinutes; }
        public void setReauthTokenMinutes(long reauthTokenMinutes) { this.reauthTokenMinutes = reauthTokenMinutes; }
    }

    public static class Security {
        private String encryptionKeyBase64;
        private int maxFailedLoginAttempts = 5;
        private int lockoutMinutes = 15;
        private boolean devReturnResetCode = false;
        private String allowedOrigins = "*";

        public String getEncryptionKeyBase64() { return encryptionKeyBase64; }
        public void setEncryptionKeyBase64(String encryptionKeyBase64) { this.encryptionKeyBase64 = encryptionKeyBase64; }
        public int getMaxFailedLoginAttempts() { return maxFailedLoginAttempts; }
        public void setMaxFailedLoginAttempts(int maxFailedLoginAttempts) { this.maxFailedLoginAttempts = maxFailedLoginAttempts; }
        public int getLockoutMinutes() { return lockoutMinutes; }
        public void setLockoutMinutes(int lockoutMinutes) { this.lockoutMinutes = lockoutMinutes; }
        public boolean isDevReturnResetCode() { return devReturnResetCode; }
        public void setDevReturnResetCode(boolean devReturnResetCode) { this.devReturnResetCode = devReturnResetCode; }
        public String getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(String allowedOrigins) { this.allowedOrigins = allowedOrigins; }
    }

    public static class Storage {
        private long maxUploadBytes = 15_728_640L;

        public long getMaxUploadBytes() { return maxUploadBytes; }
        public void setMaxUploadBytes(long maxUploadBytes) { this.maxUploadBytes = maxUploadBytes; }
    }

    public static class Mail {
        private boolean enabled = false;
        private String from = "noreply@ownly.local";

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getFrom() { return from; }
        public void setFrom(String from) { this.from = from; }
    }

    public Jwt getJwt() { return jwt; }
    public void setJwt(Jwt jwt) { this.jwt = jwt; }
    public Security getSecurity() { return security; }
    public void setSecurity(Security security) { this.security = security; }
    public Storage getStorage() { return storage; }
    public void setStorage(Storage storage) { this.storage = storage; }
    public Mail getMail() { return mail; }
    public void setMail(Mail mail) { this.mail = mail; }
}
