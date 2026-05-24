package com.asl.liquemix.controller;

import com.asl.liquemix.dto.AdminLoginRequest;
import com.asl.liquemix.dto.GoogleLoginRequest;
import com.asl.liquemix.security.RefreshCookieService;
import com.asl.liquemix.service.AuthService;
import com.asl.liquemix.service.AuthService.TokenPair;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.json.simple.JSONObject;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.asl.liquemix.utils.ResponseBuilder.success;
import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "Login, refresh, logout")
public class AuthController {

    private final AuthService authService;
    private final RefreshCookieService refreshCookieService;

    @Operation(summary = "Google login",
            description = "Verifies a Firebase Google ID token. Returns an access token in the body and " +
                    "sets the refresh token as an HttpOnly cookie.")
    @PostMapping("/google")
    public ResponseEntity<JSONObject> googleLogin(@Valid @RequestBody GoogleLoginRequest request,
                                                  HttpServletResponse response) {
        TokenPair pair = authService.googleLogin(request);
        refreshCookieService.set(response, pair.refreshToken());
        return ok(success(pair.body(), "Login successful").getJson());
    }

    @Operation(summary = "Admin login (email + password)",
            description = "Validates admin credentials and issues access + refresh tokens. " +
                    "Admins are created exclusively via Flyway migrations.")
    @PostMapping("/admin/login")
    public ResponseEntity<JSONObject> adminLogin(@Valid @RequestBody AdminLoginRequest request,
                                                 HttpServletResponse response) {
        TokenPair pair = authService.adminLogin(request);
        refreshCookieService.set(response, pair.refreshToken());
        return ok(success(pair.body(), "Login successful").getJson());
    }

    @Operation(summary = "Refresh access token",
            description = "Reads the refresh token from the HttpOnly cookie and rotates the pair.")
    @PostMapping("/refresh")
    public ResponseEntity<JSONObject> refresh(HttpServletRequest request, HttpServletResponse response) {
        String refresh = refreshCookieService.read(request).orElse(null);
        TokenPair pair = authService.refresh(refresh);
        refreshCookieService.set(response, pair.refreshToken());
        return ok(success(pair.body(), "Token refreshed").getJson());
    }

    @Operation(summary = "Logout", description = "Clears the refresh token cookie.")
    @PostMapping("/logout")
    public ResponseEntity<JSONObject> logout(HttpServletResponse response) {
        refreshCookieService.clear(response);
        return ok(success(null, "Logged out").getJson());
    }
}
