package com.nimble.gateway.repository;

import com.nimble.gateway.domain.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {
    Optional<UserAccount> findByCpf(String cpf);
    Optional<UserAccount> findByEmail(String email);
}