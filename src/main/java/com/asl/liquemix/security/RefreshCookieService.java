package com.asl.liquemix.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class RefreshCookieService {

    public static final String COOKIE_NAME = "refresh_token";

    private final boolean secure;
    private final int maxAgeSeconds;

    public RefreshCookieService(
            @Value("${application.cookie.secure}") boolean secure,
            @Value("${application.security.jwt.refresh-token-expiration}") long refreshExpireMs) {
        this.secure = secure;
        this.maxAgeSeconds = (int) (refreshExpireMs / 1000);
    }

    public void set(HttpServletResponse response, String refreshToken) {
        Cookie cookie = new Cookie(COOKIE_NAME, refreshToken);
        cookie.setHttpOnly(true);
        cookie.setSecure(secure);
        cookie.setPath("/");
        cookie.setMaxAge(maxAgeSeconds);
        // SameSite is set manually since Servlet Cookie API doesn't expose it.
        response.addCookie(cookie);
        response.addHeader("Set-Cookie", buildSameSiteCookie(refreshToken, maxAgeSeconds));
    }

    public void clear(HttpServletResponse response) {
        response.addHeader("Set-Cookie", buildSameSiteCookie("", 0));
    }

    public Optional<String> read(HttpServletRequest request) {
        if (request.getCookies() == null) return Optional.empty();
        for (Cookie c : request.getCookies()) {
            if (COOKIE_NAME.equals(c.getName())) return Optional.ofNullable(c.getValue());
        }
        return Optional.empty();
    }

    private String buildSameSiteCookie(String value, int maxAge) {
        StringBuilder sb = new StringBuilder();
        sb.append(COOKIE_NAME).append('=').append(value);
        sb.append("; Path=/");
        sb.append("; Max-Age=").append(maxAge);
        sb.append("; HttpOnly");
        if (secure) {
            sb.append("; Secure; SameSite=None");
        } else {
            sb.append("; SameSite=Lax");
        }
        return sb.toString();
    }
}
