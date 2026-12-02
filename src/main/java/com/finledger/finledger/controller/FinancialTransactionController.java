package com.finledger.finledger.controller;

import com.finledger.finledger.dto.transaction.*;
import com.finledger.finledger.service.FinancialOperationService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/transactions")
public class FinancialTransactionController {

    private final FinancialOperationService financialOperationService;

    public FinancialTransactionController(
            FinancialOperationService financialOperationService
    ) {
        this.financialOperationService = financialOperationService;
    }

    @PostMapping("/deposit")
    public ResponseEntity<Map<String, Object>> deposit(
            Authentication authentication,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody DepositRequest request
    ) {
        Map<String, Object> response =
                financialOperationService.deposit(
                        authentication.getName(),
                        idempotencyKey,
                        request.accountId(),
                        request.amount(),
                        request.currency()
                );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/withdraw")
    public ResponseEntity<Map<String, Object>> withdraw(
            Authentication authentication,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody WithdrawalRequest request
    ) {
        Map<String, Object> response =
                financialOperationService.withdraw(
                        authentication.getName(),
                        idempotencyKey,
                        request.accountId(),
                        request.amount(),
                        request.currency()
                );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/transfer")
    public ResponseEntity<Map<String, Object>> transfer(
            Authentication authentication,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody TransferRequest request
    ) {
        Map<String, Object> response =
                financialOperationService.transfer(
                        authentication.getName(),
                        idempotencyKey,
                        request.sourceAccountId(),
                        request.destinationAccountId(),
                        request.amount(),
                        request.currency()
                );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}