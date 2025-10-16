package com.nimble.gateway.dto;

import com.nimble.gateway.domain.Charge;
import com.nimble.gateway.domain.ChargeStatus;
import com.nimble.gateway.domain.PaymentMethod;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public class ChargeResponse {
    private UUID id;
    private UUID originatorId;
    private UUID recipientId;
    private BigDecimal amount;
    private String description;
    private ChargeStatus status;
    private PaymentMethod paymentMethod;
    private UUID payerId;
    private Instant createdAt;
    private Instant paidAt;
    private Instant cancelledAt;

    public static ChargeResponse of(Charge c) {
        ChargeResponse r = new ChargeResponse();
        r.id = c.getId();
        r.originatorId = c.getOriginator().getId();
        r.recipientId = c.getRecipient().getId();
        r.amount = c.getAmount();
        r.description = c.getDescription();
        r.status = c.getStatus();
        r.paymentMethod = c.getPaymentMethod();
        r.payerId = c.getPayer() != null ? c.getPayer().getId() : null;
        r.createdAt = c.getCreatedAt();
        r.paidAt = c.getPaidAt();
        r.cancelledAt = c.getCancelledAt();
        return r;
    }

    public UUID getId() { return id; }
    public UUID getOriginatorId() { return originatorId; }
    public UUID getRecipientId() { return recipientId; }
    public BigDecimal getAmount() { return amount; }
    public String getDescription() { return description; }
    public ChargeStatus getStatus() { return status; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public UUID getPayerId() { return payerId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getPaidAt() { return paidAt; }
    public Instant getCancelledAt() { return cancelledAt; }
}