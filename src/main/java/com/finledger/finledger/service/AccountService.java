
package com.finledger.finledger.service;

import com.finledger.finledger.dto.account.AccountResponse;
import com.finledger.finledger.dto.account.CreateAccountRequest;
import com.finledger.finledger.entity.Account;
import com.finledger.finledger.entity.User;
import com.finledger.finledger.repository.AccountRepository;
import com.finledger.finledger.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;

    public AccountService(
            AccountRepository accountRepository,
            UserRepository userRepository) {
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public AccountResponse createAccount(
            String authenticatedEmail,
            CreateAccountRequest request) {

        User user = getUser(authenticatedEmail);

        String currency = request.currency()
                .trim()
                .toUpperCase(Locale.ROOT);

        String accountNumber = generateAccountNumber();

        Account account = new Account(
                user,
                accountNumber,
                currency
        );

        Account savedAccount = accountRepository.save(account);

        return AccountResponse.from(savedAccount);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getMyAccounts(String authenticatedEmail) {

        User user = getUser(authenticatedEmail);

        return accountRepository.findAllByUser_Id(user.getId())
                .stream()
                .map(AccountResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccount(
            String authenticatedEmail,
            Long accountId) {

        User user = getUser(authenticatedEmail);

        Account account = accountRepository
                .findByIdAndUser_Id(accountId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Account not found"
                ));

        return AccountResponse.from(account);
    }

    private User getUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));
    }

    private String generateAccountNumber() {

        String accountNumber;

        do {
            accountNumber = "FL" +
                    UUID.randomUUID()
                            .toString()
                            .replace("-", "")
                            .substring(0, 28);

        } while (accountRepository.existsByAccountNumber(accountNumber));

        return accountNumber;
    }
}
