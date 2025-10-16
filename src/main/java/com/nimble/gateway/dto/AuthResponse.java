package com.nimble.gateway.dto;

import java.math.BigDecimal;
import java.util.UUID;

public class AuthResponse {
    private String token;
    private UUID userId;
    private String name;
    private String cpf;
    private String email;
    private BigDecimal balance;

    public AuthResponse() {}

    public AuthResponse(String token, UUID userId, String name, String cpf, String email, BigDecimal balance) {
        this.token = token;
        this.userId = userId;
        this.name = name;
        this.cpf = cpf;
        this.email = email;
        this.balance = balance;
    }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCpf() { return cpf; }
    public void setCpf(String cpf) { this.cpf = cpf; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }
}