package com.nimble.gateway.service;

import com.nimble.gateway.domain.*;
import com.nimble.gateway.dto.ChargeCreateRequest;
import com.nimble.gateway.dto.PaymentRequest;
import com.nimble.gateway.exception.BadRequestException;
import com.nimble.gateway.exception.ForbiddenException;
import com.nimble.gateway.exception.NotFoundException;
import com.nimble.gateway.integration.AuthorizerClient;
import com.nimble.gateway.repository.ChargeRepository;
import com.nimble.gateway.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ChargeService {

    private final ChargeRepository chargeRepo;
    private final UserAccountRepository userRepo;
    private final AuthorizerClient authorizerClient;

    public ChargeService(ChargeRepository chargeRepo, UserAccountRepository userRepo, AuthorizerClient authorizerClient) {
        this.chargeRepo = chargeRepo;
        this.userRepo = userRepo;
        this.authorizerClient = authorizerClient;
    }

    @Transactional
    public Charge createCharge(UUID originatorId, ChargeCreateRequest req) {
        if (req.getAmount() == null || req.getAmount().signum() <= 0) {
            throw new BadRequestException("Valor da cobrança deve ser positivo");
        }
        UserAccount originator = userRepo.findById(originatorId)
                .orElseThrow(() -> new NotFoundException("Originador não encontrado"));
        String cpfDigits = req.getRecipientCpf().replaceAll("\\D", "");
        UserAccount recipient = userRepo.findByCpf(cpfDigits)
                .orElseThrow(() -> new NotFoundException("Destinatário não encontrado"));
        if (originator.getId().equals(recipient.getId())) {
            throw new BadRequestException("Não é permitido criar cobrança para o próprio CPF");
        }
        Charge charge = new Charge(originator, recipient, req.getAmount(), req.getDescription());
        return chargeRepo.save(charge);
    }

    @Transactional(readOnly = true)
    public List<Charge> getSent(UUID originatorId, ChargeStatus status) {
        UserAccount originator = userRepo.findById(originatorId)
                .orElseThrow(() -> new NotFoundException("Originador não encontrado"));
        return chargeRepo.findByOriginatorAndStatus(originator, status);
    }

    @Transactional(readOnly = true)
    public List<Charge> getReceived(UUID recipientId, ChargeStatus status) {
        UserAccount recipient = userRepo.findById(recipientId)
                .orElseThrow(() -> new NotFoundException("Destinatário não encontrado"));
        return chargeRepo.findByRecipientAndStatus(recipient, status);
    }

    @Transactional
    public Charge payCharge(UUID chargeId, UUID payerId, PaymentRequest request) {
        Charge charge = chargeRepo.findById(chargeId)
                .orElseThrow(() -> new NotFoundException("Cobrança não encontrada"));
        if (charge.getStatus() != ChargeStatus.PENDING) {
            throw new BadRequestException("Cobrança não está pendente");
        }
        UserAccount payer = userRepo.findById(payerId)
                .orElseThrow(() -> new NotFoundException("Pagador não encontrado"));

        if (charge.getRecipient().getId().equals(payer.getId())) {
            throw new BadRequestException("Não é permitido pagar cobrança para o próprio CPF");
        }

        if (request.getMethod() == PaymentMethod.BALANCE) {
            BigDecimal amount = charge.getAmount();
            if (payer.getBalance().compareTo(amount) < 0) {
                throw new BadRequestException("Saldo insuficiente para pagamento");
            }
            // Debita pagador, credita destinatário
            payer.setBalance(payer.getBalance().subtract(amount));
            UserAccount recipient = charge.getRecipient();
            recipient.setBalance(recipient.getBalance().add(amount));
            userRepo.save(payer);
            userRepo.save(recipient);
            charge.setStatus(ChargeStatus.PAID);
            charge.setPaymentMethod(PaymentMethod.BALANCE);
            charge.setPayer(payer);
            charge.setPaidAt(Instant.now());
            return chargeRepo.save(charge);
        } else if (request.getMethod() == PaymentMethod.CREDIT_CARD) {
            if (request.getCard() == null) {
                throw new BadRequestException("Dados do cartão são obrigatórios para pagamento com cartão de crédito");
            }
            boolean authorized = authorizerClient.authorize();
            if (!authorized) {
                throw new BadRequestException("Pagamento negado pelo autorizador externo");
            }
            // Credita destinatário, sem alterar saldo do pagador
            UserAccount recipient = charge.getRecipient();
            recipient.setBalance(recipient.getBalance().add(charge.getAmount()));
            userRepo.save(recipient);
            charge.setStatus(ChargeStatus.PAID);
            charge.setPaymentMethod(PaymentMethod.CREDIT_CARD);
            charge.setPayer(payer);
            charge.setPaidAt(Instant.now());
            return chargeRepo.save(charge);
        } else {
            throw new BadRequestException("Método de pagamento inválido");
        }
    }

    @Transactional
    public Charge cancelCharge(UUID chargeId, UUID requesterId) {
        Charge charge = chargeRepo.findById(chargeId)
                .orElseThrow(() -> new NotFoundException("Cobrança não encontrada"));
        if (!charge.getOriginator().getId().equals(requesterId)) {
            throw new ForbiddenException("Apenas o originador pode cancelar a cobrança");
        }
        if (charge.getStatus() == ChargeStatus.CANCELLED) {
            return charge; // já cancelada
        }
        if (charge.getStatus() == ChargeStatus.PENDING) {
            charge.setStatus(ChargeStatus.CANCELLED);
            charge.setCancelledAt(Instant.now());
            return chargeRepo.save(charge);
        }
        if (charge.getStatus() == ChargeStatus.PAID) {
            if (charge.getPaymentMethod() == PaymentMethod.BALANCE) {
                UserAccount payer = charge.getPayer();
                UserAccount recipient = charge.getRecipient();
                BigDecimal amount = charge.getAmount();
                if (recipient.getBalance().compareTo(amount) < 0) {
                    throw new BadRequestException("Saldo do destinatário insuficiente para estorno");
                }
                // Estorna: retira do destinatário e retorna ao pagador
                recipient.setBalance(recipient.getBalance().subtract(amount));
                payer.setBalance(payer.getBalance().add(amount));
                userRepo.save(recipient);
                userRepo.save(payer);
                charge.setStatus(ChargeStatus.CANCELLED);
                charge.setCancelledAt(Instant.now());
                return chargeRepo.save(charge);
            } else if (charge.getPaymentMethod() == PaymentMethod.CREDIT_CARD) {
                boolean authorized = authorizerClient.authorize();
                if (!authorized) {
                    throw new BadRequestException("Cancelamento negado pelo autorizador externo");
                }
                // Reverte crédito do destinatário
                UserAccount recipient = charge.getRecipient();
                BigDecimal amount = charge.getAmount();
                if (recipient.getBalance().compareTo(amount) < 0) {
                    throw new BadRequestException("Saldo do destinatário insuficiente para estorno");
                }
                recipient.setBalance(recipient.getBalance().subtract(amount));
                userRepo.save(recipient);
                charge.setStatus(ChargeStatus.CANCELLED);
                charge.setCancelledAt(Instant.now());
                return chargeRepo.save(charge);
            }
        }
        throw new BadRequestException("Estado da cobrança inválido para cancelamento");
    }
}
