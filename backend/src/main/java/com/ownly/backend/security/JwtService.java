package com.ownly.backend.security;

import com.ownly.backend.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Date;
import java.util.List;

@Service
public class JwtService {

    public static final String SCOPE_ACCESS = "access";
    public static final String SCOPE_REAUTH = "reauth";

    private final AppProperties props;
    private SecretKey signingKey;
    private final SecureRandom secureRandom = new SecureRandom();

    public JwtService(AppProperties props) {
        this.props = props;
    }

    @PostConstruct
    void init() {
        String rawSecret = props.getJwt().getSecret();
        if (rawSecret == null || rawSecret.isBlank()) {
            throw new IllegalStateException("OWNLY_JWT_SECRET environment variable must be configured.");
        }
        byte[] keyBytes;
        try {
            keyBytes = Base64.getDecoder().decode(rawSecret);
        } catch (IllegalArgumentException ex) {
            keyBytes = rawSecret.getBytes(StandardCharsets.UTF_8);
        }
        if (keyBytes.length < 32) {
            throw new IllegalStateException("OWNLY_JWT_SECRET must decode to at least 32 bytes (256 bits).");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateAccessToken(String userId, String username, String email, List<String> roles) {
        Instant now = Instant.now();
        Instant exp = now.plus(props.getJwt().getAccessTokenMinutes(), ChronoUnit.MINUTES);
        return Jwts.builder()
                .subject(userId)
                .claim("username", username)
                .claim("email", email)
                .claim("roles", roles)
                .claim("scope", SCOPE_ACCESS)
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(signingKey)
                .compact();
    }

    public String generateReauthToken(String userId) {
        Instant now = Instant.now();
        Instant exp = now.plus(props.getJwt().getReauthTokenMinutes(), ChronoUnit.MINUTES);
        return Jwts.builder()
                .subject(userId)
                .claim("scope", SCOPE_REAUTH)
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(signingKey)
                .compact();
    }

    public Claims parseAndVerify(String token, String expectedScope) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        String scope = claims.get("scope", String.class);
        if (!expectedScope.equals(scope)) {
            throw new IllegalArgumentException("Invalid token scope");
        }
        return claims;
    }

    public String generateOpaqueRefreshToken() {
        byte[] bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to hash token", ex);
        }
    }
}
