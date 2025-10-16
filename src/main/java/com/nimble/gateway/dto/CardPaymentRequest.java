package com.nimble.gateway.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CardPaymentRequest {
    @NotBlank
    @Size(min = 12, max = 19)
    private String number;

    @NotBlank
    // formato MM/YY
    @Pattern(regexp = "^(0[1-9]|1[0-2])/[0-9]{2}$")
    private String expiration;

    @NotBlank
    @Size(min = 3, max = 4)
    private String cvv;

    public String getNumber() { return number; }
    public void setNumber(String number) { this.number = number; }
    public String getExpiration() { return expiration; }
    public void setExpiration(String expiration) { this.expiration = expiration; }
    public String getCvv() { return cvv; }
    public void setCvv(String cvv) { this.cvv = cvv; }
}