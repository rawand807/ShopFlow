package com.shopflow.backend.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;
import java.util.UUID;

/** Creation et verification des JWT. Le claim "type" distingue access token et refresh token. */
@Component
public class JwtUtil {

    private static final String TYPE = "type";
    public static final String ACCESS = "access";
    public static final String REFRESH = "refresh";

    private final Key key;
    private final long accessExpirationMs;
    private final long refreshExpirationMs;

    public JwtUtil(@Value("${jwt.secret}") String secret,
                   @Value("${jwt.expiration}") long accessExpirationMs,
                   @Value("${jwt.refreshExpiration}") long refreshExpirationMs) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessExpirationMs = accessExpirationMs;
        this.refreshExpirationMs = refreshExpirationMs;
    }

    public String generateAccessToken(String email, String role) {
        return build(email, ACCESS, accessExpirationMs, role);
    }

    public String generateRefreshToken(String email) {
        return build(email, REFRESH, refreshExpirationMs, null);
    }

    private String build(String email, String type, long ttlMs, String role) {
        long now = System.currentTimeMillis();
        var builder = Jwts.builder()
                .setSubject(email)
                .setId(UUID.randomUUID().toString())
                .claim(TYPE, type)
                .setIssuedAt(new Date(now))
                .setExpiration(new Date(now + ttlMs));
        if (role != null) {
            builder.claim("role", role);
        }
        return builder.signWith(key, SignatureAlgorithm.HS256).compact();
    }

    /** Verifie la signature et l'expiration. Leve JwtException si le token est invalide. */
    public Claims parse(String token) throws JwtException {
        return Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody();
    }

    public boolean isType(Claims claims, String expected) {
        return expected.equals(claims.get(TYPE, String.class));
    }

    public long getAccessExpirationSeconds() {
        return accessExpirationMs / 1000;
    }

    public long getRefreshExpirationMs() {
        return refreshExpirationMs;
    }
}
