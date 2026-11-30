
package com.finledger.finledger.repository;

import com.finledger.finledger.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByAccountNumber(String accountNumber);

    List<Account> findAllByUser_Id(Long userId);

    Optional<Account> findByIdAndUser_Id(Long accountId, Long userId);

    Optional<Account> findByCurrencyAndSystemTrue(String currency);

    boolean existsByAccountNumber(String accountNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT a
        FROM Account a
        WHERE a.id IN :accountIds
        ORDER BY a.id
        """)
    List<Account> findAllByIdInForUpdateOrderById(
            @Param("accountIds") List<Long> accountIds
    );
}
