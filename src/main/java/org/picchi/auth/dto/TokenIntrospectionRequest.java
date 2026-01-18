package org.picchi.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TokenIntrospectionRequest {
    @NotBlank(message = "Token is required")
    private String token;
}