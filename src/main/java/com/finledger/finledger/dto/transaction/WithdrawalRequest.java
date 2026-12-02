package com.finledger.finledger.dto.transaction;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record WithdrawalRequest(

        @NotNull
        Long accountId,

        @NotNull
        @DecimalMin("0.01")
        @Digits(integer = 17, fraction = 2)
        BigDecimal amount,

        @NotBlank
        @Pattern(regexp = "[A-Za-z]{3}")
        String currency
) {}