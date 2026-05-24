package com.asl.liquemix.service.impl;

import com.asl.liquemix.dto.AdminLoginRequest;
import com.asl.liquemix.dto.GoogleLoginRequest;
import com.asl.liquemix.entity.Admin;
import com.asl.liquemix.entity.User;
import com.asl.liquemix.enums.Role;
import com.asl.liquemix.enums.UserStatus;
import com.asl.liquemix.exception.CustomMessagePresentException;
import com.asl.liquemix.repository.AdminRepository;
import com.asl.liquemix.repository.UserRepository;
import com.asl.liquemix.response.AuthResponse;
import com.asl.liquemix.security.JwtGenerator;
import com.asl.liquemix.service.AuthService;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtGenerator jwtGenerator;

    @Override
    @Transactional
    public TokenPair googleLogin(GoogleLoginRequest request) {
        FirebaseToken decoded = verifyFirebase(request.getIdToken());
        User user = createOrUpdateUser(decoded);
        String subject = user.getFirebaseUserId();
        String access = jwtGenerator.generateAccessToken(subject, Role.USER);
        String refresh = jwtGenerator.generateRefreshToken(subject, Role.USER);

        AuthResponse body = AuthResponse.builder()
                .accessToken(access)
                .accessTokenExpiresIn(jwtGenerator.getAccessTokenExpireMs())
                .role(Role.USER)
                .id(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .build();
        return new TokenPair(body, refresh);
    }

    @Override
    public TokenPair adminLogin(AdminLoginRequest request) {
        Admin admin = adminRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new CustomMessagePresentException("Invalid email or password"));
        if (!Boolean.TRUE.equals(admin.getIsActive())) {
            throw new CustomMessagePresentException("Admin account is disabled");
        }
        if (!passwordEncoder.matches(request.getPassword(), admin.getPasswordHash())) {
            throw new CustomMessagePresentException("Invalid email or password");
        }
        String subject = admin.getEmail();
        String access = jwtGenerator.generateAccessToken(subject, Role.ADMIN);
        String refresh = jwtGenerator.generateRefreshToken(subject, Role.ADMIN);

        AuthResponse body = AuthResponse.builder()
                .accessToken(access)
                .accessTokenExpiresIn(jwtGenerator.getAccessTokenExpireMs())
                .role(Role.ADMIN)
                .id(admin.getId())
                .email(admin.getEmail())
                .firstName(admin.getFirstName())
                .lastName(admin.getLastName())
                .build();
        return new TokenPair(body, refresh);
    }

    @Override
    public TokenPair refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new CustomMessagePresentException("Refresh token missing");
        }
        if (!jwtGenerator.isRefreshToken(refreshToken)) {
            throw new CustomMessagePresentException("Not a refresh token");
        }
        String subject = jwtGenerator.getSubject(refreshToken);
        Role role = jwtGenerator.getRole(refreshToken);

        AuthResponse.AuthResponseBuilder builder = AuthResponse.builder()
                .accessToken(jwtGenerator.generateAccessToken(subject, role))
                .accessTokenExpiresIn(jwtGenerator.getAccessTokenExpireMs())
                .role(role);

        if (role == Role.ADMIN) {
            Admin admin = adminRepository.findByEmail(subject)
                    .orElseThrow(() -> new CustomMessagePresentException("Admin no longer exists"));
            builder.id(admin.getId())
                    .email(admin.getEmail())
                    .firstName(admin.getFirstName())
                    .lastName(admin.getLastName());
        } else {
            User user = userRepository.findByFirebaseUserId(subject)
                    .orElseThrow(() -> new CustomMessagePresentException("User no longer exists"));
            builder.id(user.getId())
                    .email(user.getEmail())
                    .firstName(user.getFirstName())
                    .lastName(user.getLastName());
        }

        String rotatedRefresh = jwtGenerator.generateRefreshToken(subject, role);
        return new TokenPair(builder.build(), rotatedRefresh);
    }

    private FirebaseToken verifyFirebase(String idToken) {
        try {
            return FirebaseAuth.getInstance().verifyIdToken(idToken);
        } catch (FirebaseAuthException e) {
            log.warn("Firebase token verification failed: {}", e.getMessage());
            throw new CustomMessagePresentException("Invalid Google ID token");
        }
    }

    private User createOrUpdateUser(FirebaseToken decoded) {
        String email = decoded.getEmail();
        if (email == null || email.isBlank()) {
            throw new CustomMessagePresentException("Google account did not provide an email");
        }
        String normalized = email.toLowerCase(Locale.ROOT);
        String firebaseUid = decoded.getUid();

        Optional<User> existing = userRepository.findByFirebaseUserId(firebaseUid);
        User user = existing.orElseGet(User::new);
        user.setFirebaseUserId(firebaseUid);
        user.setEmail(normalized);
        user.setUserStatus(UserStatus.Active);

        if (decoded.getName() != null && !decoded.getName().isBlank()
                && (user.getFirstName() == null || user.getFirstName().isBlank())) {
            String[] parts = decoded.getName().trim().split("\\s+");
            if (parts.length > 1) {
                user.setFirstName(String.join(" ", Arrays.copyOf(parts, parts.length - 1)));
                user.setLastName(parts[parts.length - 1]);
            } else {
                user.setFirstName(parts[0]);
                user.setLastName("");
            }
        }
        if (user.getFirstName() == null) user.setFirstName(normalized);
        if (user.getLastName() == null) user.setLastName("");

        return userRepository.save(user);
    }
}
