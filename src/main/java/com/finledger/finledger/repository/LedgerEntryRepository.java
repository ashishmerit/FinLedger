
package com.finledger.finledger.repository;

import com.finledger.finledger.entity.LedgerEntry;
import com.finledger.finledger.entity.LedgerEntryType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public interface LedgerEntryRepository
        extends JpaRepository<LedgerEntry, Long> {

    List<LedgerEntry> findAllByTransaction_Id(Long transactionId);

    List<LedgerEntry> findAllByAccount_IdOrderByCreatedAtDesc(
            Long accountId
    );

    @Query("""
        SELECT
            COALESCE(
                SUM(
                    CASE WHEN e.entryType = :credit
                    THEN e.amount ELSE 0 END
                ), 0
            ),
            COALESCE(
                SUM(
                    CASE WHEN e.entryType = :debit
                    THEN e.amount ELSE 0 END
                ), 0
            )
        FROM LedgerEntry e
        WHERE e.account.id = :accountId
          AND (:fromDate IS NULL OR e.createdAt >= :fromDate)
          AND (:toDate IS NULL OR e.createdAt <= :toDate)
        """)
    List<Object[]> calculateStatementTotals(
            @Param("accountId") Long accountId,
            @Param("credit") LedgerEntryType credit,
            @Param("debit") LedgerEntryType debit,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate
    );
}
