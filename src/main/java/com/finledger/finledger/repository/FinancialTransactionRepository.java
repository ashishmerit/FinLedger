
package com.finledger.finledger.repository;

import com.finledger.finledger.entity.FinancialTransaction;
import com.finledger.finledger.entity.TransactionStatus;
import com.finledger.finledger.entity.TransactionType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface FinancialTransactionRepository
        extends JpaRepository<FinancialTransaction, Long> {

    @Query(
        value = """
            SELECT t
            FROM FinancialTransaction t
            JOIN t.sourceAccount sa
            JOIN t.destinationAccount da
            LEFT JOIN sa.user sourceOwner
            LEFT JOIN da.user destinationOwner
            WHERE
                (sourceOwner.id = :userId
                 OR destinationOwner.id = :userId)
            AND (:accountId IS NULL
                 OR sa.id = :accountId
                 OR da.id = :accountId)
            AND (:type IS NULL
                 OR t.transactionType = :type)
            AND (:status IS NULL
                 OR t.status = :status)
            AND (:fromDate IS NULL
                 OR t.createdAt >= :fromDate)
            AND (:toDate IS NULL
                 OR t.createdAt <= :toDate)
            """,
        countQuery = """
            SELECT COUNT(t)
            FROM FinancialTransaction t
            JOIN t.sourceAccount sa
            JOIN t.destinationAccount da
            LEFT JOIN sa.user sourceOwner
            LEFT JOIN da.user destinationOwner
            WHERE
                (sourceOwner.id = :userId
                 OR destinationOwner.id = :userId)
            AND (:accountId IS NULL
                 OR sa.id = :accountId
                 OR da.id = :accountId)
            AND (:type IS NULL
                 OR t.transactionType = :type)
            AND (:status IS NULL
                 OR t.status = :status)
            AND (:fromDate IS NULL
                 OR t.createdAt >= :fromDate)
            AND (:toDate IS NULL
                 OR t.createdAt <= :toDate)
            """
    )
    Page<FinancialTransaction> findUserTransactions(
            @Param("userId") Long userId,
            @Param("accountId") Long accountId,
            @Param("type") TransactionType type,
            @Param("status") TransactionStatus status,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            Pageable pageable
    );

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
        SELECT t
        FROM FinancialTransaction t
        JOIN FETCH t.sourceAccount
        JOIN FETCH t.destinationAccount
        JOIN FETCH t.initiatedByUser
        WHERE t.id = :transactionId
        """)
        Optional<FinancialTransaction> findByIdForUpdate(
                @Param("transactionId") Long transactionId
        );

        boolean existsByReversesTransaction_Id(Long transactionId);

}
