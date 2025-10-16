package com.nimble.gateway.controller;

import com.nimble.gateway.domain.UserAccount;
import com.nimble.gateway.dto.AuthResponse;
import com.nimble.gateway.dto.DepositRequest;
import com.nimble.gateway.dto.RegisterRequest;
import com.nimble.gateway.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import com.nimble.gateway.exception.ForbiddenException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.ok(userService.register(request));
    }

    @PostMapping("/deposit")
    public ResponseEntity<UserAccount> deposit(@Valid @RequestBody DepositRequest request) {
        UUID userId = currentUserId();
        UserAccount updated = userService.deposit(userId, request.getAmount());
        return ResponseEntity.ok(updated);
    }

    @GetMapping("/me")
    public ResponseEntity<UserAccount> me() {
        UUID userId = currentUserId();
        UserAccount user = userService.get(userId);
        return ResponseEntity.ok(user);
    }

    private UUID currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getPrincipal() == null) {
            throw new ForbiddenException("Não autenticado");
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof UUID) {
            return (UUID) principal;
        }
        if (principal instanceof String) {
            try {
                return UUID.fromString((String) principal);
            } catch (IllegalArgumentException e) {
                throw new ForbiddenException("Principal inválido");
            }
        }
        throw new ForbiddenException("Principal inválido");
    }
}