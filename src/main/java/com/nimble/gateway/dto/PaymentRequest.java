package com.nimble.gateway.dto;

import com.nimble.gateway.domain.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public class PaymentRequest {
    @NotNull
    private PaymentMethod method;

    @Valid
    private CardPaymentRequest card;

    public PaymentMethod getMethod() { return method; }
    public void setMethod(PaymentMethod method) { this.method = method; }
    public CardPaymentRequest getCard() { return card; }
    public void setCard(CardPaymentRequest card) { this.card = card; }
}