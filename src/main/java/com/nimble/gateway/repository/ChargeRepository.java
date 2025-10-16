package com.nimble.gateway.repository;

import com.nimble.gateway.domain.Charge;
import com.nimble.gateway.domain.ChargeStatus;
import com.nimble.gateway.domain.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ChargeRepository extends JpaRepository<Charge, UUID> {
    List<Charge> findByOriginatorAndStatus(UserAccount originator, ChargeStatus status);
    List<Charge> findByRecipientAndStatus(UserAccount recipient, ChargeStatus status);
}