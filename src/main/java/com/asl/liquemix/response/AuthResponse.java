package com.asl.liquemix.response;

import com.asl.liquemix.enums.Role;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AuthResponse {
    private String accessToken;
    private long accessTokenExpiresIn;
    private Role role;
    private Integer id;
    private String email;
    private String firstName;
    private String lastName;
}
