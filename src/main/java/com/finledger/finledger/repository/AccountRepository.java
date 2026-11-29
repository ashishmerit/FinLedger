package com.finledger.finledger.repository;

import com.finledger.finledger.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByAccountNumber(String accountNumber);

    List<Account> findAllByUser_Id(Long userId);

    Optional<Account> findByCurrencyAndSystemTrue(String currency);
}