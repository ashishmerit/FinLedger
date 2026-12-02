package com.finledger.finledger.service;

import com.finledger.finledger.entity.*;
import com.finledger.finledger.repository.UserRepository;
import com.finledger.finledger.repository.IdempotencyRecordRepository;  

import jakarta.persistence.EntityManager;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@Service
public class FinancialOperationService {

    private static final int CREATED_STATUS = 201;

    private final UserRepository userRepository;
    private final IdempotencyRecordRepository idempotencyRepository;
    private final EntityManager entityManager;
    private final SystemAccountService systemAccountService;
    private final LedgerPostingService ledgerPostingService;

    public FinancialOperationService(
            UserRepository userRepository,
            IdempotencyRecordRepository idempotencyRepository,
            EntityManager entityManager,
            SystemAccountService systemAccountService,
            LedgerPostingService ledgerPostingService
    ) {
        this.userRepository = userRepository;
        this.idempotencyRepository = idempotencyRepository;
        this.entityManager = entityManager;
        this.systemAccountService = systemAccountService;
        this.ledgerPostingService = ledgerPostingService;
    }

    @Transactional
    public Map<String, Object> deposit(
            String email,
            String idempotencyKey,
            Long accountId,
            BigDecimal amount,
            String currency
    ) {
        User user = findUser(email);
        BigDecimal normalizedAmount = normalizeAmount(amount);
        String normalizedCurrency = normalizeCurrency(currency);

        Account clearingAccount =
                systemAccountService.getOrCreateClearingAccount(
                        normalizedCurrency
                );

        return execute(
                user,
                idempotencyKey,
                IdempotencyOperation.DEPOSIT,
                clearingAccount.getId(),
                accountId,
                normalizedAmount,
                normalizedCurrency
        );
    }

    @Transactional
    public Map<String, Object> withdraw(
            String email,
            String idempotencyKey,
            Long accountId,
            BigDecimal amount,
            String currency
    ) {
        User user = findUser(email);
        BigDecimal normalizedAmount = normalizeAmount(amount);
        String normalizedCurrency = normalizeCurrency(currency);

        Account clearingAccount =
                systemAccountService.getOrCreateClearingAccount(
                        normalizedCurrency
                );

        return execute(
                user,
                idempotencyKey,
                IdempotencyOperation.WITHDRAWAL,
                accountId,
                clearingAccount.getId(),
                normalizedAmount,
                normalizedCurrency
        );
    }

    @Transactional
    public Map<String, Object> transfer(
            String email,
            String idempotencyKey,
            Long sourceAccountId,
            Long destinationAccountId,
            BigDecimal amount,
            String currency
    ) {
        User user = findUser(email);
        BigDecimal normalizedAmount = normalizeAmount(amount);
        String normalizedCurrency = normalizeCurrency(currency);

        return execute(
                user,
                idempotencyKey,
                IdempotencyOperation.TRANSFER,
                sourceAccountId,
                destinationAccountId,
                normalizedAmount,
                normalizedCurrency
        );
    }

    private Map<String, Object> execute(
            User user,
            String idempotencyKey,
            IdempotencyOperation operation,
            Long sourceAccountId,
            Long destinationAccountId,
            BigDecimal amount,
            String currency
    ) {
        validateIdempotencyKey(idempotencyKey);
        idempotencyKey = idempotencyKey.trim();

        String requestHash = createRequestHash(
                operation,
                sourceAccountId,
                destinationAccountId,
                amount,
                currency
        );

        /*
         * Atomically claim the idempotency key.
         *
         * If another committed request already owns this key,
         * PostgreSQL inserts zero rows instead of throwing a
         * duplicate-key exception.
         */
        int inserted = entityManager.createNativeQuery("""
                INSERT INTO idempotency_records (
                    user_id,
                    idempotency_key,
                    operation_type,
                    request_hash,
                    status,
                    created_at
                )
                VALUES (
                    :userId,
                    :idempotencyKey,
                    :operationType,
                    :requestHash,
                    'PROCESSING',
                    CURRENT_TIMESTAMP
                )
                ON CONFLICT (
                    user_id,
                    operation_type,
                    idempotency_key
                )
                DO NOTHING
                """)
                .setParameter("userId", user.getId())
                .setParameter("idempotencyKey", idempotencyKey)
                .setParameter("operationType", operation.name())
                .setParameter("requestHash", requestHash)
                .executeUpdate();

        if (inserted == 0) {
            IdempotencyRecord existing =
                    idempotencyRepository
                            .findByUser_IdAndOperationTypeAndIdempotencyKey(
                                    user.getId(),
                                    operation,
                                    idempotencyKey
                            )
                            .orElseThrow(() -> new IllegalStateException(
                                    "Idempotency record not found after conflict"
                            ));

            if (!existing.getRequestHash().equals(requestHash)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Idempotency key was already used with a different request"
                );
            }

            if (existing.getStatus() == IdempotencyStatus.COMPLETED) {
                return existing.getResponseBody();
            }

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Request is still being processed. Please retry."
            );
        }

        IdempotencyRecord record =
                idempotencyRepository
                        .findByUser_IdAndOperationTypeAndIdempotencyKey(
                                user.getId(),
                                operation,
                                idempotencyKey
                        )
                        .orElseThrow(() -> new IllegalStateException(
                                "Failed to load newly created idempotency record"
                        ));

        FinancialTransaction transaction = ledgerPostingService.post(
                sourceAccountId,
                destinationAccountId,
                user.getId(),
                TransactionType.valueOf(operation.name()),
                amount,
                currency
        );

        Map<String, Object> response = createResponse(transaction);

        record.complete(
                transaction,
                response,
                CREATED_STATUS
        );

        idempotencyRepository.save(record);

        return response;
    }

    private User findUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authenticated user not found"
                ));
    }

    private Map<String, Object> createResponse(
            FinancialTransaction transaction
    ) {
        Map<String, Object> response = new LinkedHashMap<>();

        response.put("transactionId", transaction.getId());
        response.put("transactionType",
                transaction.getTransactionType().name());
        response.put("sourceAccountId",
                transaction.getSourceAccount().getId());
        response.put("destinationAccountId",
                transaction.getDestinationAccount().getId());
        response.put("amount", transaction.getAmount());
        response.put("currency", transaction.getCurrency());
        response.put("status", transaction.getStatus().name());
        response.put("createdAt", transaction.getCreatedAt().toString());

        return response;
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
                    HttpStatus.BAD_REQUEST, "Invalid amount"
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

    private void validateIdempotencyKey(String key) {
        if (key == null || key.isBlank()
                || key.length() > 255) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A valid Idempotency-Key header is required"
            );
        }
    }

    private String createRequestHash(
            IdempotencyOperation operation,
            Long sourceAccountId,
            Long destinationAccountId,
            BigDecimal amount,
            String currency
    ) {
        String canonicalRequest =
                operation.name() + "|"
                + sourceAccountId + "|"
                + destinationAccountId + "|"
                + amount.toPlainString() + "|"
                + currency;

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    canonicalRequest.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(
                    "SHA-256 algorithm is unavailable", ex
            );
        }
    }
}