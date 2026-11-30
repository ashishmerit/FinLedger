
package com.finledger.finledger.controller;

import com.finledger.finledger.dto.account.AccountResponse;
import com.finledger.finledger.dto.account.CreateAccountRequest;
import com.finledger.finledger.service.AccountService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse createAccount(
            @Valid @RequestBody CreateAccountRequest request,
            Authentication authentication) {

        return accountService.createAccount(
                authentication.getName(),
                request
        );
    }

    @GetMapping
    public List<AccountResponse> getMyAccounts(
            Authentication authentication) {

        return accountService.getMyAccounts(
                authentication.getName()
        );
    }

    @GetMapping("/{accountId}")
    public AccountResponse getAccount(
            @PathVariable Long accountId,
            Authentication authentication) {

        return accountService.getAccount(
                authentication.getName(),
                accountId
        );
    }
}
