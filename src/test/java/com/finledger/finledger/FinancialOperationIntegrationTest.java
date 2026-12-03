
package com.finledger.finledger;

import com.finledger.finledger.entity.Account;
import com.finledger.finledger.entity.User;
import com.finledger.finledger.repository.AccountRepository;
import com.finledger.finledger.repository.UserRepository;
import com.finledger.finledger.service.FinancialOperationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class FinancialOperationIntegrationTest {

    @Autowired
    private FinancialOperationService financialOperationService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private User user;
    private Account sourceAccount;
    private Account destinationAccount;

    private String email;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        email = "m4-" + suffix + "@example.com";

        user = userRepository.saveAndFlush(
                new User(email, "test-password-hash")
        );

        sourceAccount = new Account(
                user,
                "M4SRC" + suffix,
                "INR"
        );
        sourceAccount.setBalance(new BigDecimal("1000.00"));

        destinationAccount = new Account(
                user,
                "M4DST" + suffix,
                "INR"
        );

        sourceAccount = accountRepository.saveAndFlush(sourceAccount);
        destinationAccount = accountRepository.saveAndFlush(destinationAccount);
    }

    @Test
    void sameKeyAndSamePayloadShouldReturnOriginalTransaction() {
        Map<String, Object> first = transfer(
                "same-request-key",
                new BigDecimal("100.00")
        );

        Map<String, Object> second = transfer(
                "same-request-key",
                new BigDecimal("100.00")
        );

        // assertEquals(first.get("transactionId"), second.get("transactionId"));
        assertEquals(
        ((Number) first.get("transactionId")).longValue(),
        ((Number) second.get("transactionId")).longValue()
);

        assertEquals(
                0,
                new BigDecimal("900.00")
                        .compareTo(balanceOf(sourceAccount.getId()))
        );

        assertEquals(
                0,
                new BigDecimal("100.00")
                        .compareTo(balanceOf(destinationAccount.getId()))
        );

        assertEquals(1, idempotencyRecordCount("same-request-key"));
    }

    @Test
    void sameKeyWithDifferentPayloadShouldReturnConflict() {
        transfer("conflict-key", new BigDecimal("100.00"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> transfer("conflict-key", new BigDecimal("200.00"))
        );

        assertEquals(409, exception.getStatusCode().value());

        assertEquals(
                0,
                new BigDecimal("900.00")
                        .compareTo(balanceOf(sourceAccount.getId()))
        );

        assertEquals(
                0,
                new BigDecimal("100.00")
                        .compareTo(balanceOf(destinationAccount.getId()))
        );

        assertEquals(1, idempotencyRecordCount("conflict-key"));
    }

    @Test
    void failedTransferShouldRollbackIdempotencyAndLedgerChanges() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> transfer("failed-transfer-key", new BigDecimal("5000.00"))
        );

        assertEquals(400, exception.getStatusCode().value());

        assertEquals(
                0,
                new BigDecimal("1000.00")
                        .compareTo(balanceOf(sourceAccount.getId()))
        );

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(
                        balanceOf(destinationAccount.getId())
                )
        );

        // The PROCESSING idempotency record must also roll back.
        assertEquals(0, idempotencyRecordCount("failed-transfer-key"));
    }

    @Test
    void concurrentDuplicateRequestsShouldPostOnlyOnce() throws Exception {
        String key = "concurrent-key-" + UUID.randomUUID();

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<Map<String, Object>> first = executor.submit(() -> {
                ready.countDown();
                start.await();

                return transfer(key, new BigDecimal("100.00"));
            });

            Future<Map<String, Object>> second = executor.submit(() -> {
                ready.countDown();
                start.await();

                return transfer(key, new BigDecimal("100.00"));
            });

            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            Map<String, Object> firstResponse =
                    first.get(20, TimeUnit.SECONDS);

            Map<String, Object> secondResponse =
                    second.get(20, TimeUnit.SECONDS);

            // assertEquals(
            //         firstResponse.get("transactionId"),
            //         secondResponse.get("transactionId")
            // );
            assertEquals(
                    ((Number) firstResponse.get("transactionId")).longValue(),
                    ((Number) secondResponse.get("transactionId")).longValue()
            );

            assertEquals(
                    0,
                    new BigDecimal("900.00")
                            .compareTo(balanceOf(sourceAccount.getId()))
            );

            assertEquals(
                    0,
                    new BigDecimal("100.00")
                            .compareTo(balanceOf(destinationAccount.getId()))
            );

            assertEquals(1, idempotencyRecordCount(key));

        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void depositAndWithdrawalShouldUpdateBalancesCorrectly() {
        Map<String, Object> deposit = financialOperationService.deposit(
                email,
                "deposit-key",
                sourceAccount.getId(),
                new BigDecimal("50.00"),
                "INR"
        );

        assertEquals("DEPOSIT", deposit.get("transactionType"));

        assertEquals(
                0,
                new BigDecimal("1050.00")
                        .compareTo(balanceOf(sourceAccount.getId()))
        );

        Map<String, Object> withdrawal = financialOperationService.withdraw(
                email,
                "withdrawal-key",
                sourceAccount.getId(),
                new BigDecimal("25.00"),
                "INR"
        );

        assertEquals("WITHDRAWAL", withdrawal.get("transactionType"));

        assertEquals(
                0,
                new BigDecimal("1025.00")
                        .compareTo(balanceOf(sourceAccount.getId()))
        );
    }

    private Map<String, Object> transfer(String key, BigDecimal amount) {
        return financialOperationService.transfer(
                email,
                key,
                sourceAccount.getId(),
                destinationAccount.getId(),
                amount,
                "INR"
        );
    }

    private BigDecimal balanceOf(Long accountId) {
        return jdbcTemplate.queryForObject(
                "SELECT balance FROM accounts WHERE id = ?",
                BigDecimal.class,
                accountId
        );
    }

    private int idempotencyRecordCount(String key) {
        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM idempotency_records
                WHERE user_id = ?
                  AND idempotency_key = ?
                  AND operation_type = 'TRANSFER'
                """,
                Integer.class,
                user.getId(),
                key
        );

        return count == null ? 0 : count;
    }
}
