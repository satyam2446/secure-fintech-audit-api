package com.satyam.auditapi.service;

import com.satyam.auditapi.dto.AuthResponse;
import com.satyam.auditapi.dto.LoginRequest;
import com.satyam.auditapi.dto.RegisterRequest;
import com.satyam.auditapi.entity.Role;
import com.satyam.auditapi.entity.UserAccount;
import com.satyam.auditapi.exception.ApiException;
import com.satyam.auditapi.repository.UserAccountRepository;
import com.satyam.auditapi.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserAccountRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditLogService auditLogService;

    public AuthService(UserAccountRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req, String clientIp) {
        String normalizedEmail = req.email().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }

        // Public self-registration always assigns least-privilege USER role
        UserAccount user = new UserAccount(
                req.fullName().trim(),
                normalizedEmail,
                passwordEncoder.encode(req.password()),
                Role.USER
        );
        userRepository.save(user);

        auditLogService.recordEvent(normalizedEmail, "USER_REGISTERED", clientIp, "New user account created with role USER");
        String token = jwtService.generateToken(user.getEmail(), user.getRole());
        return new AuthResponse(token, "Bearer", user.getEmail(), user.getRole().name());
    }

    @Transactional
    public AuthResponse login(LoginRequest req, String clientIp) {
        String normalizedEmail = req.email().trim().toLowerCase();
        UserAccount user = userRepository.findByEmail(normalizedEmail).orElse(null);

        if (user == null || !passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            auditLogService.recordEvent(normalizedEmail, "LOGIN_FAILED", clientIp, "Invalid credentials attempt");
            // Generic error avoids account enumeration
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }

        auditLogService.recordEvent(user.getEmail(), "LOGIN_SUCCESS", clientIp, "Authenticated via JWT");
        String token = jwtService.generateToken(user.getEmail(), user.getRole());
        return new AuthResponse(token, "Bearer", user.getEmail(), user.getRole().name());
    }
}
