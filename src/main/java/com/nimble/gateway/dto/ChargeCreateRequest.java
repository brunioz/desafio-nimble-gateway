package com.nimble.gateway.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public class ChargeCreateRequest {
    @NotBlank
    private String recipientCpf;

    @NotNull
    @Positive
    private BigDecimal amount;

    private String description;

    public String getRecipientCpf() { return recipientCpf; }
    public void setRecipientCpf(String recipientCpf) { this.recipientCpf = recipientCpf; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}