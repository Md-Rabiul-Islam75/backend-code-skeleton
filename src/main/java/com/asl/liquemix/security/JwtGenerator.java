package com.asl.liquemix.security;

import com.asl.liquemix.enums.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;

@Component
public class JwtGenerator {

    private static final String CLAIM_ROLE = "role";
    private static final String CLAIM_TOKEN_TYPE = "type";
    private static final String TOKEN_TYPE_ACCESS = "access";
    private static final String TOKEN_TYPE_REFRESH = "refresh";

    private final Key signingKey;
    private final long accessTokenExpire;
    private final long refreshTokenExpire;

    public JwtGenerator(
            @Value("${application.security.jwt.secret-key}") String secretKey,
            @Value("${application.security.jwt.access-token-expiration}") long accessTokenExpire,
            @Value("${application.security.jwt.refresh-token-expiration}") long refreshTokenExpire) {
        this.signingKey = Keys.hmacShaKeyFor(secretKey.getBytes(StandardCharsets.UTF_8));
        this.accessTokenExpire = accessTokenExpire;
        this.refreshTokenExpire = refreshTokenExpire;
    }

    public String generateAccessToken(String subject, Role role) {
        return build(subject, role, TOKEN_TYPE_ACCESS, accessTokenExpire);
    }

    public String generateRefreshToken(String subject, Role role) {
        return build(subject, role, TOKEN_TYPE_REFRESH, refreshTokenExpire);
    }

    public long getRefreshTokenExpireMs() {
        return refreshTokenExpire;
    }

    public long getAccessTokenExpireMs() {
        return accessTokenExpire;
    }

    private String build(String subject, Role role, String type, long expireMs) {
        Date now = new Date();
        return Jwts.builder()
                .setSubject(subject)
                .setIssuedAt(now)
                .setExpiration(new Date(now.getTime() + expireMs))
                .claim(CLAIM_ROLE, role.name())
                .claim(CLAIM_TOKEN_TYPE, type)
                .signWith(signingKey, SignatureAlgorithm.HS256)
                .compact();
    }

    public Claims parse(String token) {
        try {
            return Jwts.parserBuilder()
                    .setSigningKey(signingKey)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
        } catch (Exception ex) {
            throw new AuthenticationCredentialsNotFoundException("JWT token is not valid", ex);
        }
    }

    public String getSubject(String token) {
        return parse(token).getSubject();
    }

    public Role getRole(String token) {
        return Role.valueOf(parse(token).get(CLAIM_ROLE, String.class));
    }

    public boolean isRefreshToken(String token) {
        return TOKEN_TYPE_REFRESH.equals(parse(token).get(CLAIM_TOKEN_TYPE, String.class));
    }

    public boolean isAccessToken(String token) {
        return TOKEN_TYPE_ACCESS.equals(parse(token).get(CLAIM_TOKEN_TYPE, String.class));
    }
}
