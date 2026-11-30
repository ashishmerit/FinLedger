package com.finledger.finledger.service;

import com.finledger.finledger.entity.*;
import com.finledger.finledger.repository.AccountRepository;
import com.finledger.finledger.repository.FinancialTransactionRepository;
import com.finledger.finledger.repository.LedgerEntryRepository;
import com.finledger.finledger.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class LedgerPostingService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final FinancialTransactionRepository transactionRepository;
    private final LedgerEntryRepository ledgerEntryRepository;

    public LedgerPostingService(
            AccountRepository accountRepository,
            UserRepository userRepository,
            FinancialTransactionRepository transactionRepository,
            LedgerEntryRepository ledgerEntryRepository
    ) {
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
    }

    @Transactional
    public FinancialTransaction post(
            Long sourceAccountId,
            Long destinationAccountId,
            Long initiatedByUserId,
            TransactionType type,
            BigDecimal requestedAmount,
            String requestedCurrency
    ) {
        if (sourceAccountId == null
                || destinationAccountId == null
                || sourceAccountId.equals(destinationAccountId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Source and destination accounts must be different"
            );
        }

        if (type == null || type == TransactionType.REVERSAL) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported transaction type"
            );
        }

        BigDecimal amount = normalizeAmount(requestedAmount);
        String currency = normalizeCurrency(requestedCurrency);

        User initiatedBy = userRepository.findById(initiatedByUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"
                ));

        List<Long> accountIds = List.of(
                sourceAccountId,
                destinationAccountId
        );

        List<Account> lockedAccounts =
                accountRepository.findAllByIdInForUpdateOrderById(accountIds);

        if (lockedAccounts.size() != 2) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Account not found"
            );
        }

        Map<Long, Account> accountsById = lockedAccounts.stream()
                .collect(Collectors.toMap(Account::getId, Function.identity()));

        Account source = accountsById.get(sourceAccountId);
        Account destination = accountsById.get(destinationAccountId);

        validateAccounts(source, destination, initiatedBy, type, currency);

        if (!source.isSystem()
                && source.getBalance().compareTo(amount) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Insufficient balance"
            );
        }

        FinancialTransaction transaction = new FinancialTransaction(
                source,
                destination,
                initiatedBy,
                type,
                amount,
                currency
        );

        transaction = transactionRepository.saveAndFlush(transaction);

        LedgerEntry debit = new LedgerEntry(
                transaction,
                source,
                LedgerEntryType.DEBIT,
                amount
        );

        LedgerEntry credit = new LedgerEntry(
                transaction,
                destination,
                LedgerEntryType.CREDIT,
                amount
        );

        ledgerEntryRepository.saveAll(List.of(debit, credit));

        source.adjustBalance(amount.negate());
        destination.adjustBalance(amount);

        return transaction;
    }

    private void validateAccounts(
            Account source,
            Account destination,
            User initiatedBy,
            TransactionType type,
            String currency
    ) {
        if (source.getStatus() != AccountStatus.ACTIVE
                || destination.getStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Both accounts must be active"
            );
        }

        if (!source.getCurrency().equals(currency)
                || !destination.getCurrency().equals(currency)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Transaction currency must match both accounts"
            );
        }

        switch (type) {
            case DEPOSIT -> {
                if (!source.isSystem()
                        || destination.isSystem()
                        || !belongsTo(destination, initiatedBy)) {
                    throw new ResponseStatusException(
                            HttpStatus.FORBIDDEN,
                            "Invalid deposit account ownership"
                    );
                }
            }

            case WITHDRAWAL -> {
                if (source.isSystem()
                        || !destination.isSystem()
                        || !belongsTo(source, initiatedBy)) {
                    throw new ResponseStatusException(
                            HttpStatus.FORBIDDEN,
                            "Invalid withdrawal account ownership"
                    );
                }
            }

            case TRANSFER -> {
                if (source.isSystem() || destination.isSystem()
                        || !belongsTo(source, initiatedBy)) {
                    throw new ResponseStatusException(
                            HttpStatus.FORBIDDEN,
                            "Invalid transfer account ownership"
                    );
                }
            }

            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported transaction type"
            );
        }
    }

    private boolean belongsTo(Account account, User user) {
        return account.getUser() != null
                && account.getUser().getId().equals(user.getId());
    }

    private BigDecimal normalizeAmount(BigDecimal amount) {
        if (amount == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Amount is required"
            );
        }

        try {
            amount = amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Amount cannot have more than 2 decimal places"
            );
        }

        if (amount.compareTo(BigDecimal.ZERO) <= 0
                || amount.precision() > 19) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Amount must be positive and within the supported range"
            );
        }

        return amount;
    }

    private String normalizeCurrency(String currency) {
        if (currency == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Currency is required"
            );
        }

        String normalized = currency.trim().toUpperCase(Locale.ROOT);

        if (!normalized.matches("[A-Z]{3}")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid currency"
            );
        }

        return normalized;
    }
}