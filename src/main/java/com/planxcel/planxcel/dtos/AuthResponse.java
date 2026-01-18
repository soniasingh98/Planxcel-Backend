package com.planxcel.planxcel.dtos;

import lombok.*;

/**
 * DTO for authentication response (Login/Register)
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuthResponse {

    private Long userId;
    private String username;
    private String email;
    private String role;
    private String token;
    private String message;
}

