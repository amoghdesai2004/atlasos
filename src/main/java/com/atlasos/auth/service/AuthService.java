
package com.atlasos.auth.service;

import com.atlasos.audit.service.AuditLogService;

import com.atlasos.auth.dto.LoginRequest;
import com.atlasos.auth.dto.LoginResponse;
import com.atlasos.auth.dto.RegisterRequest;

import com.atlasos.common.exception.DuplicateResourceException;

import com.atlasos.user.dto.UserResponse;
import com.atlasos.user.entity.User;
import com.atlasos.user.entity.UserRole;
import com.atlasos.user.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditLogService auditLogService;
    private final long expirationMs;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuditLogService auditLogService,
            @Value("${jwt.expiration-ms}") long expirationMs) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditLogService = auditLogService;
        this.expirationMs = expirationMs;
    }

    // USER REGISTRATION
    @Transactional
    public UserResponse register(RegisterRequest request) {

        if (userRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException(
                    "A user with this email already exists"
            );
        }

        User user = new User();

        user.setName(request.name());
        user.setEmail(request.email());

        user.setPasswordHash(
                passwordEncoder.encode(request.password())
        );

        user.setRole(UserRole.ENGINEER);

        User savedUser = userRepository.save(user);

        // Record successful user registration.
        auditLogService.log(
                "USER_REGISTERED",
                "USER",
                savedUser.getId(),
                "New engineer registered"
        );

        return new UserResponse(
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getEmail(),
                savedUser.getRole(),
                savedUser.getCreatedAt(),
                savedUser.getUpdatedAt()
        );
    }

    // USER LOGIN
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "Invalid email or password"
                        )
                );

        // Reject legacy accounts without a password hash.
        if (user.getPasswordHash() == null
                || !passwordEncoder.matches(
                        request.password(),
                        user.getPasswordHash())) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid email or password"
            );
        }

        String token = jwtService.generateToken(user);

        return new LoginResponse(
                token,
                "Bearer",
                expirationMs / 1000,
                user.getId(),
                user.getEmail(),
                user.getRole()
        );
    }
}
