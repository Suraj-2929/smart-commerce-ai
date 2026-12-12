package com.smartcommerce.gateway.controller;

import com.smartcommerce.gateway.security.JwtUtil;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;
    private final Map<String, UserRecord> users = new ConcurrentHashMap<>();

    public record UserRecord(String username, String passwordHash, String role) {}
    public record AuthRequest(String username, String password) {}
    public record AuthResponse(String username, String role, String token, String message, String error) {}

    public AuthController(JwtUtil jwtUtil, PasswordEncoder passwordEncoder) {
        this.jwtUtil = jwtUtil;
        this.passwordEncoder = passwordEncoder;

        // Pre-seed demo accounts for immediate testing and Web UI login
        users.put("dheeraj", new UserRecord("dheeraj", passwordEncoder.encode("password123"), "ROLE_USER"));
        users.put("admin", new UserRecord("admin", passwordEncoder.encode("admin123"), "ROLE_ADMIN"));
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody AuthRequest request) {
        if (request.username() == null || request.username().isBlank()
                || request.password() == null || request.password().length() < 4) {
            return ResponseEntity.badRequest()
                    .body(new AuthResponse(null, null, null, null, "Username required and password must be at least 4 characters"));
        }

        String normalizedUser = request.username().trim().toLowerCase();
        if (users.containsKey(normalizedUser)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new AuthResponse(null, null, null, null, "Username already exists"));
        }

        users.put(normalizedUser, new UserRecord(normalizedUser, passwordEncoder.encode(request.password()), "ROLE_USER"));
        String token = jwtUtil.generateToken(normalizedUser, "ROLE_USER");

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new AuthResponse(normalizedUser, "ROLE_USER", token, "User registered successfully", null));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody AuthRequest request) {
        if (request.username() == null || request.password() == null) {
            return ResponseEntity.badRequest()
                    .body(new AuthResponse(null, null, null, null, "Username and password are required"));
        }

        String normalizedUser = request.username().trim().toLowerCase();
        UserRecord user = users.get(normalizedUser);

        if (user == null || !passwordEncoder.matches(request.password(), user.passwordHash())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new AuthResponse(null, null, null, null, "Invalid username or password"));
        }

        String token = jwtUtil.generateToken(user.username(), user.role());
        return ResponseEntity.ok(new AuthResponse(user.username(), user.role(), token, "Login successful", null));
    }
}