package org.picchi.auth.service;

import org.picchi.auth.domain.RefreshToken;
import org.picchi.auth.domain.Role;
import org.picchi.auth.domain.User;
import org.picchi.auth.dto.*;
import org.picchi.auth.exception.InvalidCredentialsException;
import org.picchi.auth.exception.TokenRefreshException;
import org.picchi.auth.repository.RefreshTokenRepository;
import org.picchi.auth.repository.RoleRepository;
import org.picchi.auth.repository.UserRepository;
import org.picchi.auth.util.RequestContextUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final CustomUserDetailsService userDetailsService;
    private final RateLimitService rateLimitService;
    private final MfaService mfaService;
    private final TokenBlacklistService tokenBlacklistService;
    private final AuditService auditService;
    private final LoginAttemptService loginAttemptService;

    @Value("${jwt.refresh-expiration:604800000}")
    private Long refreshTokenExpiration;

    @Value("${security.max-failed-attempts:5}")
    private int maxFailedAttempts;

    @Value("${security.lockout-duration-minutes:30}")
    private int lockoutDurationMinutes;

    public AuthService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AuthenticationManager authenticationManager,
                       CustomUserDetailsService userDetailsService,
                       RateLimitService rateLimitService,
                       MfaService mfaService,
                       TokenBlacklistService tokenBlacklistService,
                       AuditService auditService,
                       LoginAttemptService loginAttemptService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.rateLimitService = rateLimitService;
        this.mfaService = mfaService;
        this.tokenBlacklistService = tokenBlacklistService;
        this.auditService = auditService;
        this.loginAttemptService = loginAttemptService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("Username already exists");
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already exists");
        }

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .enabled(true)
                .build();

        Role userRole = roleRepository.findByName(Role.RoleType.ROLE_USER)
                .orElseThrow(() -> new RuntimeException("Default role not found"));

        Set<Role> roles = new HashSet<>();
        roles.add(userRole);
        user.setRoles(roles);

        userRepository.save(user);

        auditService.logAuthEvent(user, "REGISTER", "SUCCESS", "User registered successfully");

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getUsername());
        String accessToken = jwtService.generateToken(userDetails);
        RefreshToken refreshToken = createRefreshToken(user);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken.getToken())
                .tokenType("Bearer")
                .expiresIn(3600L)
                .build();
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        if (!rateLimitService.allowRequest(request.getUsername())) {
            auditService.logAuthEvent(request.getUsername(), "LOGIN", "FAILED", "Rate limit exceeded");
            throw new RuntimeException("Too many login attempts. Please try again later.");
        }

        User user = userRepository.findByUsernameWithRoles(request.getUsername())
                .orElseThrow(() -> new InvalidCredentialsException("Invalid credentials"));

        if (user.isAccountLocked()) {
            if (user.getLockoutTime() != null &&
                    LocalDateTime.now().isAfter(user.getLockoutTime().plusMinutes(lockoutDurationMinutes))) {
                user.setAccountLocked(false);
                user.setFailedLoginAttempts(0);
                user.setLockoutTime(null);
                userRepository.save(user);
            } else {
                auditService.logAuthEvent(user, "LOGIN", "FAILED", "Account locked");
                throw new RuntimeException("Account is locked. Please try again later.");
            }
        }

        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getUsername(),
                            request.getPassword()
                    )
            );

            if (user.getFailedLoginAttempts() > 0) {
                user.setFailedLoginAttempts(0);
                userRepository.save(user);
            }

            if (user.isMfaEnabled()) {
                if (request.getOtpCode() == null || !mfaService.verifyOtp(user, request.getOtpCode())) {
                    auditService.logAuthEvent(user, "LOGIN", "MFA_REQUIRED", "MFA verification pending");
                    return AuthResponse.mfaRequired();
                }
            }

            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            String accessToken = jwtService.generateToken(userDetails);

            refreshTokenRepository.deleteByUser(user);
            RefreshToken refreshToken = createRefreshToken(user);

            List<String> roles = user.getRoles().stream()
                    .map(role -> role.getName().name())
                    .collect(Collectors.toList());

            loginAttemptService.recordLoginAttempt(user.getUsername(), true, null);
            auditService.logAuthEvent(user, "LOGIN", "SUCCESS", "User logged in successfully");

            return AuthResponse.builder()
                    .accessToken(accessToken)
                    .refreshToken(refreshToken.getToken())
                    .tokenType("Bearer")
                    .expiresIn(3600L)
                    .username(user.getUsername())
                    .roles(roles)
                    .build();

        } catch (Exception e) {
            user.setFailedLoginAttempts(user.getFailedLoginAttempts() + 1);

            if (user.getFailedLoginAttempts() >= maxFailedAttempts) {
                user.setAccountLocked(true);
                user.setLockoutTime(LocalDateTime.now());
            }

            userRepository.save(user);
            loginAttemptService.recordLoginAttempt(user.getUsername(), false, e.getMessage());
            auditService.logAuthEvent(user, "LOGIN", "FAILED", "Invalid credentials");
            throw new InvalidCredentialsException("Invalid credentials");
        }
    }

    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(request.getRefreshToken())
                .orElseThrow(() -> new TokenRefreshException("Invalid refresh token"));

        if (refreshToken.isExpired()) {
            refreshTokenRepository.delete(refreshToken);
            auditService.logAuthEvent(refreshToken.getUser(), "REFRESH_TOKEN", "FAILED", "Token expired");
            throw new TokenRefreshException("Refresh token expired");
        }

        User user = refreshToken.getUser();
        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getUsername());
        String newAccessToken = jwtService.generateToken(userDetails);

        auditService.logAuthEvent(user, "REFRESH_TOKEN", "SUCCESS", "Token refreshed successfully");

        return AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(refreshToken.getToken())
                .tokenType("Bearer")
                .expiresIn(3600L)
                .build();
    }

    @Transactional
    public void logout(String token, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        tokenBlacklistService.blacklistToken(token, 3600);
        refreshTokenRepository.deleteByUser(user);

        auditService.logAuthEvent(user, "LOGOUT", "SUCCESS", "User logged out successfully");
    }

    public TokenIntrospectionResponse introspectToken(String token) {
        try {
            if (tokenBlacklistService.isTokenBlacklisted(token)) {
                return TokenIntrospectionResponse.inactive();
            }

            if (jwtService.isTokenExpired(token)) {
                return TokenIntrospectionResponse.inactive();
            }

            String username = jwtService.extractUsername(token);
            User user = userRepository.findByUsernameWithRoles(username)
                    .orElse(null);

            if (user == null || !user.isEnabled() || user.isAccountLocked()) {
                return TokenIntrospectionResponse.inactive();
            }

            List<String> roles = jwtService.extractRoles(token);
            LocalDateTime issuedAt = jwtService.extractIssuedAtAsLocalDateTime(token);
            LocalDateTime expiresAt = jwtService.extractExpirationAsLocalDateTime(token);

            return TokenIntrospectionResponse.active(
                    username,
                    user.getId(),
                    roles,
                    issuedAt,
                    expiresAt
            );

        } catch (Exception e) {
            return TokenIntrospectionResponse.inactive();
        }
    }

    private RefreshToken createRefreshToken(User user) {
        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .token(UUID.randomUUID().toString())
                .expiryDate(LocalDateTime.now().plusSeconds(refreshTokenExpiration / 1000))
                .ipAddress(RequestContextUtil.getClientIpAddress())
                .userAgent(RequestContextUtil.getUserAgent())
                .build();

        return refreshTokenRepository.save(refreshToken);
    }

    @Transactional
    public MfaEnableResponse enableMfa(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        String secret = mfaService.generateSecret();
        user.setMfaSecret(secret);
        user.setMfaEnabled(true);
        userRepository.save(user);

        auditService.logAuthEvent(user, "MFA_ENABLE", "SUCCESS", "MFA enabled for user");

        String qrCode = mfaService.generateQrCodeUrl(user.getUsername(), secret);

        return MfaEnableResponse.builder()
                .secret(secret)
                .qrCodeUrl(qrCode)
                .message("Scan this QR code with your authenticator app")
                .build();
    }

    public boolean verifyMfa(String username, String otpCode) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        boolean valid = mfaService.verifyOtp(user, otpCode);

        if (valid) {
            auditService.logAuthEvent(user, "MFA_VERIFY", "SUCCESS", "MFA code verified");
        } else {
            auditService.logAuthEvent(user, "MFA_VERIFY", "FAILED", "Invalid MFA code");
        }

        return valid;
    }
}