package com.asl.liquemix.service;

import com.asl.liquemix.dto.AdminLoginRequest;
import com.asl.liquemix.dto.GoogleLoginRequest;
import com.asl.liquemix.response.AuthResponse;

public interface AuthService {

    /** Verifies a Firebase Google ID token, creates/updates the user, and issues internal tokens. */
    TokenPair googleLogin(GoogleLoginRequest request);

    /** Validates admin email + password against the admins table and issues internal tokens. */
    TokenPair adminLogin(AdminLoginRequest request);

    /** Re-issues an access token (and rotates refresh) from a valid refresh token. */
    TokenPair refresh(String refreshToken);

    /** Container for the tokens issued by login/refresh. */
    record TokenPair(AuthResponse body, String refreshToken) {}
}
