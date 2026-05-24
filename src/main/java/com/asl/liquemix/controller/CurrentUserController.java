package com.asl.liquemix.controller;

import com.asl.liquemix.annotation.ValidAvatar;
import com.asl.liquemix.dto.UpdateUserRequest;
import com.asl.liquemix.exception.CustomMessagePresentException;
import com.asl.liquemix.response.CurrentUserResponse;
import com.asl.liquemix.security.AuthPrincipal;
import com.asl.liquemix.service.CurrentUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.json.simple.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

import static com.asl.liquemix.utils.ResponseBuilder.error;
import static com.asl.liquemix.utils.ResponseBuilder.success;
import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/api/v1/current-user")
@RequiredArgsConstructor
@Tag(name = "Current user", description = "Authenticated user profile")
public class CurrentUserController {

    private static final Logger logger = LoggerFactory.getLogger(CurrentUserController.class);
    private final CurrentUserService currentUserService;

    @PutMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Set user avatar",
            description = "Uploads the current user's avatar to Firebase Storage. JPEG/PNG, max 5MB.")
    public ResponseEntity<JSONObject> setAvatar(
            @ValidAvatar @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal AuthPrincipal principal) {
        String firebaseUserId = requireUserSubject(principal);
        try {
            currentUserService.setAvatar(file, firebaseUserId);
            return ok(success(null, "Avatar uploaded successfully.").getJson());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(error(null, e.getMessage()).getJson());
        } catch (IOException e) {
            logger.error("Avatar upload IO error for {}: {}", firebaseUserId, e.getMessage(), e);
            return ResponseEntity.badRequest().body(error(null, e.getMessage()).getJson());
        }
    }

    @GetMapping
    @Operation(summary = "Get current user", description = "Returns the authenticated user's profile.")
    public ResponseEntity<JSONObject> getCurrentUser(@AuthenticationPrincipal AuthPrincipal principal) {
        String firebaseUserId = requireUserSubject(principal);
        CurrentUserResponse response = currentUserService.getCurrentUser(firebaseUserId);
        return ok(success(response, null).getJson());
    }

    @PutMapping
    @Operation(summary = "Update current user", description = "Updates the authenticated user's first/last name.")
    public ResponseEntity<JSONObject> updateCurrentUser(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody UpdateUserRequest request) {
        String firebaseUserId = requireUserSubject(principal);
        currentUserService.updateCurrentUser(firebaseUserId, request);
        return ok(success(null, "User details updated successfully").getJson());
    }

    private String requireUserSubject(AuthPrincipal principal) {
        if (principal == null || !principal.isUser()) {
            throw new CustomMessagePresentException("This endpoint is for user accounts");
        }
        return principal.subject();
    }
}
