
package com.finledger.finledger.service;

import com.finledger.finledger.entity.Account;
import com.finledger.finledger.repository.AccountRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
public class SystemAccountService {

    private final AccountRepository accountRepository;

    public SystemAccountService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Transactional
    public Account getOrCreateClearingAccount(String currency) {

        String normalizedCurrency = currency
                .trim()
                .toUpperCase(Locale.ROOT);

        if (!normalizedCurrency.matches("[A-Z]{3}")) {
            throw new IllegalArgumentException(
                    "Currency must contain exactly 3 letters"
            );
        }

        return accountRepository
                .findByCurrencyAndSystemTrue(normalizedCurrency)
                .orElseGet(() -> createClearingAccount(normalizedCurrency));
    }

    private Account createClearingAccount(String currency) {

        String accountNumber;

        do {
            accountNumber = "SYS" + currency +
                    UUID.randomUUID()
                            .toString()
                            .replace("-", "")
                            .substring(0, 24);

        } while (accountRepository.existsByAccountNumber(accountNumber));

        Account clearingAccount = new Account(
                accountNumber,
                currency
        );

        return accountRepository.save(clearingAccount);
    }
}
