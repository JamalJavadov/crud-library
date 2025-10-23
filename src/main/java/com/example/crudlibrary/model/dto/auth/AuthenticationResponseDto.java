package com.example.crudlibrary.model.dto.auth;

import lombok.*;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Set;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuthenticationResponseDto {
    /**
     * JWT access token (signed)
     */
    private String accessToken;

    /**
     * Adətən "Bearer"
     */
    @Builder.Default
    private String tokenType = "Bearer";

    /**
     * Token bitmə vaxtı (server vaxtına görə)
     */
    private Instant expiresAt;

    /**
     * İstifadəçi məlumatları (LDAP-dan)
     */
    private String username;
    private String email;

    /**
     * İstifadəçi rolları (LDAP qruplarından/populator-dan gələn)
     */
    private Set<String> roles;

    public static AuthenticationResponseDto of(String token,
                                  Instant expiresAt,
                                  String username,
                                  String email,
                                  Set<String> roles) {
        return AuthenticationResponseDto.builder()
                .accessToken(token)
                .expiresAt(expiresAt)
                .username(username)
                .email(email)
                .roles(roles)
                .build();
    }
}
