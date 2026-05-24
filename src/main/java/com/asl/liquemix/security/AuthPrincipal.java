package com.asl.liquemix.security;

import com.asl.liquemix.enums.Role;

public record AuthPrincipal(String subject, Role role) {
    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
    public boolean isUser() {
        return role == Role.USER;
    }
}
