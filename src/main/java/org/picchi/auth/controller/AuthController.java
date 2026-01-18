package org.picchi.auth.controller;

import org.picchi.auth.dto.*;
import org.picchi.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.ok(ApiResponse.success("User registered successfully", response));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);

        if (response.isMfaRequired()) {
            return ResponseEntity.ok(ApiResponse.success("MFA verification required", response));
        }

        return ResponseEntity.ok(ApiResponse.success("Login successful", response));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refreshToken(
            @Valid @RequestBody RefreshTokenRequest request) {
        AuthResponse response = authService.refreshToken(request);
        return ResponseEntity.ok(ApiResponse.success("Token refreshed successfully", response));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @RequestHeader("Authorization") String token,
            Authentication authentication) {
        String jwt = token.substring(7);
        authService.logout(jwt, authentication.getName());
        return ResponseEntity.ok(ApiResponse.success("Logged out successfully", null));
    }

    @PostMapping("/introspect")
    public ResponseEntity<TokenIntrospectionResponse> introspectToken(
            @Valid @RequestBody TokenIntrospectionRequest request) {
        TokenIntrospectionResponse response = authService.introspectToken(request.getToken());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/mfa/enable")
    public ResponseEntity<ApiResponse<MfaEnableResponse>> enableMfa(
            Authentication authentication) {
        MfaEnableResponse response = authService.enableMfa(authentication.getName());
        return ResponseEntity.ok(ApiResponse.success("MFA enabled successfully", response));
    }

    @PostMapping("/mfa/verify")
    public ResponseEntity<ApiResponse<Boolean>> verifyMfa(
            Authentication authentication,
            @RequestParam String code) {
        boolean valid = authService.verifyMfa(authentication.getName(), code);

        if (valid) {
            return ResponseEntity.ok(ApiResponse.success("MFA code verified", true));
        } else {
            return ResponseEntity.ok(ApiResponse.error("Invalid MFA code"));
        }
    }
}