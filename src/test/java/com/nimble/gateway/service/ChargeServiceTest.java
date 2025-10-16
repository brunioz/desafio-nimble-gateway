package com.nimble.gateway.service;

import com.nimble.gateway.domain.Charge;
import com.nimble.gateway.domain.ChargeStatus;
import com.nimble.gateway.domain.PaymentMethod;
import com.nimble.gateway.domain.UserAccount;
import com.nimble.gateway.dto.ChargeCreateRequest;
import com.nimble.gateway.dto.PaymentRequest;
import com.nimble.gateway.exception.BadRequestException;
import com.nimble.gateway.exception.ForbiddenException;
import com.nimble.gateway.exception.NotFoundException;
import com.nimble.gateway.integration.AuthorizerClient;
import com.nimble.gateway.repository.ChargeRepository;
import com.nimble.gateway.repository.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ChargeServiceTest {

    @Mock
    private ChargeRepository chargeRepo;
    @Mock
    private UserAccountRepository userRepo;
    @Mock
    private AuthorizerClient authorizerClient;

    @InjectMocks
    private ChargeService chargeService;

    private UserAccount originator;
    private UserAccount recipient;
    private UserAccount payer;

    @BeforeEach
    void setup() {
        originator = new UserAccount("Origin", "52998224725", "o@example.com", "H");
        originator.setId(UUID.randomUUID());
        recipient = new UserAccount("Rec", "11122233344", "r@example.com", "H");
        recipient.setId(UUID.randomUUID());
        payer = new UserAccount("Payer", "98765432100", "p@example.com", "H");
        payer.setId(UUID.randomUUID());
        payer.setBalance(new BigDecimal("200.00"));
    }

    @Test
    void createChargeSuccess() {
        when(userRepo.findById(originator.getId())).thenReturn(Optional.of(originator));
        when(userRepo.findByCpf("11122233344")).thenReturn(Optional.of(recipient));
        when(chargeRepo.save(any(Charge.class))).thenAnswer(inv -> inv.getArgument(0));

        ChargeCreateRequest req = new ChargeCreateRequest();
        req.setRecipientCpf("111.222.333-44");
        req.setAmount(new BigDecimal("50.00"));
        req.setDescription("Teste");

        Charge c = chargeService.createCharge(originator.getId(), req);
        assertEquals(new BigDecimal("50.00"), c.getAmount());
        assertEquals(ChargeStatus.PENDING, c.getStatus());
        assertEquals(recipient.getId(), c.getRecipient().getId());
        assertEquals(originator.getId(), c.getOriginator().getId());
    }

    @Test
    void createChargeInvalidAmountThrows() {
        ChargeCreateRequest req = new ChargeCreateRequest();
        req.setRecipientCpf("111.222.333-44");
        req.setAmount(new BigDecimal("-10.00"));
        assertThrows(BadRequestException.class, () -> chargeService.createCharge(originator.getId(), req));
    }

    @Test
    void payChargeBalanceSuccess() {
        Charge charge = new Charge(originator, recipient, new BigDecimal("100.00"), "desc");
        charge.setId(UUID.randomUUID());
        when(chargeRepo.findById(charge.getId())).thenReturn(Optional.of(charge));
        when(userRepo.findById(payer.getId())).thenReturn(Optional.of(payer));
        when(userRepo.save(any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));
        when(chargeRepo.save(any(Charge.class))).thenAnswer(inv -> inv.getArgument(0));

        PaymentRequest pr = new PaymentRequest();
        pr.setMethod(PaymentMethod.BALANCE);

        Charge paid = chargeService.payCharge(charge.getId(), payer.getId(), pr);
        assertEquals(ChargeStatus.PAID, paid.getStatus());
        assertEquals(PaymentMethod.BALANCE, paid.getPaymentMethod());
        assertEquals(payer.getId(), paid.getPayer().getId());
        assertEquals(new BigDecimal("100.00"), recipient.getBalance()); // credited
        assertEquals(new BigDecimal("100.00"), payer.getBalance()); // 200 - 100
    }

    @Test
    void payChargeBalanceInsufficientFundsThrows() {
        payer.setBalance(new BigDecimal("50.00"));
        Charge charge = new Charge(originator, recipient, new BigDecimal("100.00"), "desc");
        charge.setId(UUID.randomUUID());
        when(chargeRepo.findById(charge.getId())).thenReturn(Optional.of(charge));
        when(userRepo.findById(payer.getId())).thenReturn(Optional.of(payer));

        PaymentRequest pr = new PaymentRequest();
        pr.setMethod(PaymentMethod.BALANCE);

        assertThrows(BadRequestException.class, () -> chargeService.payCharge(charge.getId(), payer.getId(), pr));
    }

    @Test
    void payChargeCreditCardAuthorizedSuccess() {
        Charge charge = new Charge(originator, recipient, new BigDecimal("80.00"), "desc");
        charge.setId(UUID.randomUUID());
        when(chargeRepo.findById(charge.getId())).thenReturn(Optional.of(charge));
        when(userRepo.findById(payer.getId())).thenReturn(Optional.of(payer));
        when(authorizerClient.authorize()).thenReturn(true);
        when(userRepo.save(any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));
        when(chargeRepo.save(any(Charge.class))).thenAnswer(inv -> inv.getArgument(0));

        PaymentRequest pr = new PaymentRequest();
        pr.setMethod(PaymentMethod.CREDIT_CARD);
        // adicionar dados de cartão válidos para passar na verificação
        com.nimble.gateway.dto.CardPaymentRequest card = new com.nimble.gateway.dto.CardPaymentRequest();
        card.setNumber("4111111111111111");
        card.setExpiration("12/26");
        card.setCvv("123");
        pr.setCard(card);

        Charge paid = chargeService.payCharge(charge.getId(), payer.getId(), pr);
        assertEquals(ChargeStatus.PAID, paid.getStatus());
        assertEquals(PaymentMethod.CREDIT_CARD, paid.getPaymentMethod());
        assertEquals(payer.getId(), paid.getPayer().getId());
        assertEquals(new BigDecimal("80.00"), recipient.getBalance()); // credited only recipient
        assertEquals(new BigDecimal("200.00"), payer.getBalance()); // unchanged
    }

    @Test
    void payChargeCreditCardDeniedThrows() {
        Charge charge = new Charge(originator, recipient, new BigDecimal("80.00"), "desc");
        charge.setId(UUID.randomUUID());
        when(chargeRepo.findById(charge.getId())).thenReturn(Optional.of(charge));
        when(userRepo.findById(payer.getId())).thenReturn(Optional.of(payer));
        when(authorizerClient.authorize()).thenReturn(false);

        PaymentRequest pr = new PaymentRequest();
        pr.setMethod(PaymentMethod.CREDIT_CARD);
        // adicionar dados de cartão válidos para que o autorizador seja de fato chamado
        com.nimble.gateway.dto.CardPaymentRequest card = new com.nimble.gateway.dto.CardPaymentRequest();
        card.setNumber("4111111111111111");
        card.setExpiration("12/26");
        card.setCvv("123");
        pr.setCard(card);

        assertThrows(BadRequestException.class, () -> chargeService.payCharge(charge.getId(), payer.getId(), pr));
    }

    @Test
    void payChargeCreditCardMissingCardThrows() {
        Charge charge = new Charge(originator, recipient, new BigDecimal("80.00"), "desc");
        charge.setId(UUID.randomUUID());
        when(chargeRepo.findById(charge.getId())).thenReturn(Optional.of(charge));
        when(userRepo.findById(payer.getId())).thenReturn(Optional.of(payer));

        PaymentRequest pr = new PaymentRequest();
        pr.setMethod(PaymentMethod.CREDIT_CARD);
        // não definir card

        assertThrows(BadRequestException.class, () -> chargeService.payCharge(charge.getId(), payer.getId(), pr));
    }

    @Test
    void cancelChargeNotOriginatorThrows() {
        Charge charge = new Charge(originator, recipient, new BigDecimal("10.00"), "d");
        charge.setId(UUID.randomUUID());
        when(chargeRepo.findById(charge.getId())).thenReturn(Optional.of(charge));
        UUID other = UUID.randomUUID();
        assertThrows(ForbiddenException.class, () -> chargeService.cancelCharge(charge.getId(), other));
    }

    @Test
    void cancelChargePendingSetsCancelled() {
        Charge charge = new Charge(originator, recipient, new BigDecimal("10.00"), "d");
        charge.setId(UUID.randomUUID());
        when(chargeRepo.findById(charge.getId())).thenReturn(Optional.of(charge));
        when(chargeRepo.save(any(Charge.class))).thenAnswer(inv -> inv.getArgument(0));

        Charge cancelled = chargeService.cancelCharge(charge.getId(), originator.getId());
        assertEquals(ChargeStatus.CANCELLED, cancelled.getStatus());
        assertNotNull(cancelled.getCancelledAt());
    }

    @Test
    void cancelChargePaidBalanceRefunds() {
        // setup a paid charge via BALANCE
        Charge charge = new Charge(originator, recipient, new BigDecimal("30.00"), "d");
        charge.setId(UUID.randomUUID());
        charge.setStatus(ChargeStatus.PAID);
        charge.setPaymentMethod(PaymentMethod.BALANCE);
        charge.setPayer(payer);
        recipient.setBalance(new BigDecimal("50.00"));
        when(chargeRepo.findById(charge.getId())).thenReturn(Optional.of(charge));
        when(userRepo.save(any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));
        when(chargeRepo.save(any(Charge.class))).thenAnswer(inv -> inv.getArgument(0));

        Charge cancelled = chargeService.cancelCharge(charge.getId(), originator.getId());
        assertEquals(ChargeStatus.CANCELLED, cancelled.getStatus());
        assertEquals(new BigDecimal("20.00"), recipient.getBalance());
        assertEquals(new BigDecimal("230.00"), payer.getBalance());
    }

    @Test
    void cancelChargePaidCreditCardAuthorized() {
        Charge charge = new Charge(originator, recipient, new BigDecimal("40.00"), "d");
        charge.setId(UUID.randomUUID());
        charge.setStatus(ChargeStatus.PAID);
        charge.setPaymentMethod(PaymentMethod.CREDIT_CARD);
        charge.setPayer(payer);
        recipient.setBalance(new BigDecimal("100.00"));
        when(chargeRepo.findById(charge.getId())).thenReturn(Optional.of(charge));
        when(authorizerClient.authorize()).thenReturn(true);
        when(userRepo.save(any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));
        when(chargeRepo.save(any(Charge.class))).thenAnswer(inv -> inv.getArgument(0));

        Charge cancelled = chargeService.cancelCharge(charge.getId(), originator.getId());
        assertEquals(ChargeStatus.CANCELLED, cancelled.getStatus());
        assertEquals(new BigDecimal("60.00"), recipient.getBalance());
        assertEquals(new BigDecimal("200.00"), payer.getBalance());
    }

    @Test
    void payChargeToSelfThrows() {
        // cobrança cujo destinatário é o próprio pagador
        Charge charge = new Charge(originator, payer, new BigDecimal("10.00"), "d");
        charge.setId(UUID.randomUUID());
        when(chargeRepo.findById(charge.getId())).thenReturn(Optional.of(charge));
        when(userRepo.findById(payer.getId())).thenReturn(Optional.of(payer));

        PaymentRequest pr = new PaymentRequest();
        pr.setMethod(PaymentMethod.BALANCE);

        assertThrows(BadRequestException.class, () -> chargeService.payCharge(charge.getId(), payer.getId(), pr));
    }
}