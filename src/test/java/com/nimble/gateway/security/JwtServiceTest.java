package com.nimble.gateway.security;

import com.nimble.gateway.domain.UserAccount;
import org.junit.jupiter.api.Test;

import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Encoders;
import io.jsonwebtoken.security.Keys;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class JwtServiceTest {

    @Test
    void generateAndValidateToken() {
        String base64Secret = Encoders.BASE64.encode(Keys.secretKeyFor(SignatureAlgorithm.HS256).getEncoded());
        long expiration = 60; // seconds
        JwtService jwtService = new JwtService(base64Secret, expiration);

        UUID id = UUID.randomUUID();
        UserAccount user = new UserAccount("Fulano", "52998224725", "fulano@example.com", "hash");
        user.setId(id);

        String token = jwtService.generateToken(user);
        assertNotNull(token);
        assertTrue(jwtService.isTokenValid(token));
        assertEquals(id, jwtService.extractUserId(token));
    }
}