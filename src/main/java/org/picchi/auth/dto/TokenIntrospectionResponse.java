package org.picchi.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TokenIntrospectionResponse {
    private boolean active;
    private String username;
    private String subject;
    private List<String> roles;
    private List<String> authorities;
    private Long userId;
    private LocalDateTime issuedAt;
    private LocalDateTime expiresAt;
    private String tokenType;
    private String clientId;
    private String scope;

    public static TokenIntrospectionResponse inactive() {
        return TokenIntrospectionResponse.builder()
                .active(false)
                .build();
    }

    public static TokenIntrospectionResponse active(
            String username,
            Long userId,
            List<String> roles,
            LocalDateTime issuedAt,
            LocalDateTime expiresAt
    ) {
        return TokenIntrospectionResponse.builder()
                .active(true)
                .username(username)
                .subject(username)
                .userId(userId)
                .roles(roles)
                .authorities(roles)
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .tokenType("Bearer")
                .build();
    }
}