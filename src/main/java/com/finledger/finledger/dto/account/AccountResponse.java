
package com.finledger.finledger.dto.account;

import com.finledger.finledger.entity.Account;

import java.math.BigDecimal;
import java.time.Instant;

public record AccountResponse(
    Long id,
    String accountNumber,
    BigDecimal balance,
    String currency,
    String status,
    Instant createdAt
) {
    public static AccountResponse from(Account account) {
        return new AccountResponse(
            account.getId(),
            account.getAccountNumber(),
            account.getBalance(),
            account.getCurrency(),
            account.getStatus().name(),
            account.getCreatedAt()
        );
    }
}
