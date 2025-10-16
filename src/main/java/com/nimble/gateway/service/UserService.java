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
import com.nimble.gateway.util.CpfValidator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

@Service
public class UserService {

    private final UserAccountRepository userRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthorizerClient authorizerClient;

    public UserService(UserAccountRepository userRepo, PasswordEncoder passwordEncoder,
                       JwtService jwtService, AuthorizerClient authorizerClient) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authorizerClient = authorizerClient;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String cpfDigits = req.getCpf().replaceAll("\\D", "");
        if (!CpfValidator.isValid(cpfDigits)) {
            throw new BadRequestException("CPF inválido");
        }
        if (userRepo.findByCpf(cpfDigits).isPresent()) {
            throw new BadRequestException("CPF já cadastrado");
        }
        if (userRepo.findByEmail(req.getEmail()).isPresent()) {
            throw new BadRequestException("E-mail já cadastrado");
        }
        String hash = passwordEncoder.encode(req.getPassword());
        UserAccount user = new UserAccount(req.getName(), cpfDigits, req.getEmail(), hash);
        userRepo.save(user);
        String token = jwtService.generateToken(user);
        return new AuthResponse(token, user.getId(), user.getName(), user.getCpf(), user.getEmail(), user.getBalance());
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        String login = req.getCpfOrEmail();
        Optional<UserAccount> userOpt;
        String digits = login.replaceAll("\\D", "");
        if (digits.matches("\\d{11}")) {
            userOpt = userRepo.findByCpf(digits);
        } else {
            userOpt = userRepo.findByEmail(login);
        }
        UserAccount user = userOpt.orElseThrow(() -> new NotFoundException("Usuário não encontrado"));
        if (!passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Credenciais inválidas");
        }
        String token = jwtService.generateToken(user);
        return new AuthResponse(token, user.getId(), user.getName(), user.getCpf(), user.getEmail(), user.getBalance());
    }

    @Transactional
    public UserAccount deposit(UUID userId, BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new BadRequestException("Valor de depósito deve ser positivo");
        }
        boolean authorized = authorizerClient.authorize();
        if (!authorized) {
            throw new BadRequestException("Depósito não autorizado pelo autorizador externo");
        }
        UserAccount user = userRepo.findById(userId).orElseThrow(() -> new NotFoundException("Usuário não encontrado"));
        user.setBalance(user.getBalance().add(amount));
        return userRepo.save(user);
    }

    @Transactional(readOnly = true)
    public UserAccount get(UUID userId) {
        return userRepo.findById(userId).orElseThrow(() -> new NotFoundException("Usuário não encontrado"));
    }
}