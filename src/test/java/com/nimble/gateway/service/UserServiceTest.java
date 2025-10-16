package com.nimble.gateway.service;

import com.nimble.gateway.domain.UserAccount;
import com.nimble.gateway.dto.AuthResponse;
import com.nimble.gateway.dto.LoginRequest;
import com.nimble.gateway.dto.RegisterRequest;
import com.nimble.gateway.exception.BadRequestException;
import com.nimble.gateway.exception.NotFoundException;
import com.nimble.gateway.integration.AuthorizerClient;
import com.nimble.gateway.repository.UserAccountRepository;
import com.nimble.gateway.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    @Mock
    private UserAccountRepository userRepo;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;
    @Mock
    private AuthorizerClient authorizerClient;

    @InjectMocks
    private UserService userService;

    private RegisterRequest reg;

    @BeforeEach
    void setup() {
        reg = new RegisterRequest();
        reg.setName("Fulano");
        reg.setCpf("529.982.247-25");
        reg.setEmail("fulano@example.com");
        reg.setPassword("secret123");
    }

    @Test
    void registerSuccess() {
        when(userRepo.findByCpf("52998224725")).thenReturn(Optional.empty());
        when(userRepo.findByEmail("fulano@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("secret123")).thenReturn("HASH");
        when(jwtService.generateToken(any())).thenReturn("token123");
        when(userRepo.save(any(UserAccount.class))).thenAnswer(inv -> {
            UserAccount u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });

        AuthResponse resp = userService.register(reg);
        assertNotNull(resp.getToken());
        assertNotNull(resp.getUserId());
        assertEquals("Fulano", resp.getName());
        assertEquals("52998224725", resp.getCpf());
        assertEquals("fulano@example.com", resp.getEmail());

        ArgumentCaptor<UserAccount> captor = ArgumentCaptor.forClass(UserAccount.class);
        verify(userRepo).save(captor.capture());
        assertEquals("HASH", captor.getValue().getPasswordHash());
    }

    @Test
    void registerInvalidCpfThrows() {
        RegisterRequest bad = new RegisterRequest();
        bad.setName("Teste");
        bad.setCpf("12345678900");
        bad.setEmail("t@example.com");
        bad.setPassword("xpto123");
        assertThrows(BadRequestException.class, () -> userService.register(bad));
    }

    @Test
    void loginByCpfSuccess() {
        UUID id = UUID.randomUUID();
        UserAccount user = new UserAccount("Fulano", "52998224725", "fulano@example.com", "HASH");
        user.setId(id);
        when(userRepo.findByCpf("52998224725")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret123", "HASH")).thenReturn(true);
        when(jwtService.generateToken(user)).thenReturn("token123");

        LoginRequest login = new LoginRequest();
        login.setCpfOrEmail("529.982.247-25");
        login.setPassword("secret123");

        AuthResponse resp = userService.login(login);
        assertEquals(id, resp.getUserId());
        assertEquals("token123", resp.getToken());
    }

    @Test
    void loginByEmailInvalidPasswordThrows() {
        UUID id = UUID.randomUUID();
        UserAccount user = new UserAccount("Fulano", "52998224725", "fulano@example.com", "HASH");
        user.setId(id);
        when(userRepo.findByEmail("fulano@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("badpass", "HASH")).thenReturn(false);

        LoginRequest login = new LoginRequest();
        login.setCpfOrEmail("fulano@example.com");
        login.setPassword("badpass");

        assertThrows(BadRequestException.class, () -> userService.login(login));
    }

    @Test
    void depositAuthorizedSuccess() {
        UUID id = UUID.randomUUID();
        UserAccount user = new UserAccount("Fulano", "52998224725", "fulano@example.com", "HASH");
        user.setId(id);
        user.setBalance(new BigDecimal("100.00"));
        when(authorizerClient.authorize()).thenReturn(true);
        when(userRepo.findById(id)).thenReturn(Optional.of(user));
        when(userRepo.save(any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));

        UserAccount updated = userService.deposit(id, new BigDecimal("50.00"));
        assertEquals(new BigDecimal("150.00"), updated.getBalance());
    }

    @Test
    void depositUnauthorizedThrows() {
        UUID id = UUID.randomUUID();
        when(authorizerClient.authorize()).thenReturn(false);
        assertThrows(BadRequestException.class, () -> userService.deposit(id, new BigDecimal("10.00")));
    }

    @Test
    void depositInvalidAmountThrows() {
        UUID id = UUID.randomUUID();
        assertThrows(BadRequestException.class, () -> userService.deposit(id, new BigDecimal("0")));
        assertThrows(BadRequestException.class, () -> userService.deposit(id, new BigDecimal("-1")));
        assertThrows(BadRequestException.class, () -> userService.deposit(id, null));
    }
}