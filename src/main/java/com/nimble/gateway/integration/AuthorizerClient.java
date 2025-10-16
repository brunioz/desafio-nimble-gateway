package com.nimble.gateway.integration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.Map;

@Component
public class AuthorizerClient {

    private final RestTemplate restTemplate;
    private final String url;
    private final boolean alwaysAllow;

    public AuthorizerClient(RestTemplateBuilder builder,
                            @Value("${authorizer.url:https://zsy6tx7aql.execute-api.saeast-1.amazonaws.com/authorizer}") String url,
                            @Value("${authorizer.alwaysAllow:false}") boolean alwaysAllow) {
        this.restTemplate = builder
                .setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(5))
                .build();
        this.url = url;
        this.alwaysAllow = alwaysAllow;
    }

    public boolean authorize() {
        if (alwaysAllow) {
            return true;
        }
        try {
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                return false;
            }
            String raw = response.getBody();
            // Primeiro tenta JSON com campo booleano 'authorized'
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> map = new com.fasterxml.jackson.databind.ObjectMapper().readValue(raw, Map.class);
                Object val = map.get("authorized");
                if (val instanceof Boolean) {
                    return (Boolean) val;
                }
                Object status = map.get("status");
                if (status instanceof String) {
                    String s = ((String) status).trim().toLowerCase();
                    if (s.equals("authorized") || s.equals("approved")) return true;
                    if (s.equals("denied") || s.equals("unauthorized")) return false;
                }
            } catch (Exception ignored) {
                // não é JSON, cai para interpretação de texto
            }
            // Interpretação de texto simples: aceita apenas tokens exatos
            String token = raw.trim().toLowerCase().replaceAll("[\\p{Punct}\\s]+", "");
            if (token.equals("authorized") || token.equals("approved") || token.equals("true")) return true;
            if (token.equals("denied") || token.equals("unauthorized") || token.equals("false") || token.equals("notauthorized")) return false;
            return false;
        } catch (Exception e) {
            return false;
        }
    }
}