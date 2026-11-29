package com.finledger.finledger;

import com.finledger.finledger.entity.Account;
import com.finledger.finledger.entity.User;
import com.finledger.finledger.repository.AccountRepository;
import com.finledger.finledger.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class UserAccountPersistenceTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Test
    void shouldPersistUserAndMultipleAccounts() {

        String email = "m1-" + UUID.randomUUID() + "@example.com";

        User user = new User(email, "test-password-hash");
        User savedUser = userRepository.saveAndFlush(user);

        Account firstAccount = new Account(
                savedUser,
                "FL" + UUID.randomUUID().toString()
                        .replace("-", "").substring(0, 16),
                "INR"
        );

        Account secondAccount = new Account(
                savedUser,
                "FL" + UUID.randomUUID().toString()
                        .replace("-", "").substring(0, 16),
                "INR"
        );

        accountRepository.save(firstAccount);
        accountRepository.saveAndFlush(secondAccount);

        assertThat(savedUser.getId()).isNotNull();

        assertThat(userRepository.findByEmailIgnoreCase(email))
                .isPresent();

        assertThat(accountRepository.findAllByUser_Id(savedUser.getId()))
                .hasSize(2);

        assertThat(firstAccount.getBalance())
                .isEqualByComparingTo(BigDecimal.ZERO);
    }
}