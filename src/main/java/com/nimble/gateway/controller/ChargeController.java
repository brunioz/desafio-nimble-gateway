package com.nimble.gateway.controller;

import com.nimble.gateway.domain.Charge;
import com.nimble.gateway.domain.ChargeStatus;
import com.nimble.gateway.dto.ChargeCreateRequest;
import com.nimble.gateway.dto.ChargeResponse;
import com.nimble.gateway.dto.PaymentRequest;
import com.nimble.gateway.service.ChargeService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import com.nimble.gateway.exception.ForbiddenException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/charges")
public class ChargeController {

    private final ChargeService chargeService;

    public ChargeController(ChargeService chargeService) {
        this.chargeService = chargeService;
    }

    @PostMapping
    public ResponseEntity<ChargeResponse> create(@Valid @RequestBody ChargeCreateRequest request) {
        UUID originatorId = currentUserId();
        Charge charge = chargeService.createCharge(originatorId, request);
        return ResponseEntity.ok(ChargeResponse.of(charge));
    }

    @GetMapping("/sent")
    public ResponseEntity<List<ChargeResponse>> getSent(@RequestParam("status") ChargeStatus status) {
        UUID originatorId = currentUserId();
        List<ChargeResponse> list = chargeService.getSent(originatorId, status)
                .stream().map(ChargeResponse::of).collect(Collectors.toList());
        return ResponseEntity.ok(list);
    }

    @GetMapping("/received")
    public ResponseEntity<List<ChargeResponse>> getReceived(@RequestParam("status") ChargeStatus status) {
        UUID recipientId = currentUserId();
        List<ChargeResponse> list = chargeService.getReceived(recipientId, status)
                .stream().map(ChargeResponse::of).collect(Collectors.toList());
        return ResponseEntity.ok(list);
    }

    @PostMapping("/{id}/pay")
    public ResponseEntity<ChargeResponse> pay(@PathVariable("id") UUID id, @Valid @RequestBody PaymentRequest request) {
        UUID payerId = currentUserId();
        Charge charge = chargeService.payCharge(id, payerId, request);
        return ResponseEntity.ok(ChargeResponse.of(charge));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<ChargeResponse> cancel(@PathVariable("id") UUID id) {
        UUID requesterId = currentUserId();
        Charge charge = chargeService.cancelCharge(id, requesterId);
        return ResponseEntity.ok(ChargeResponse.of(charge));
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