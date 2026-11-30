package com.finledger.finledger.repository;

import com.finledger.finledger.entity.LedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LedgerEntryRepository
        extends JpaRepository<LedgerEntry, Long> {

    List<LedgerEntry> findAllByTransaction_Id(Long transactionId);

    List<LedgerEntry> findAllByAccount_IdOrderByCreatedAtDesc(Long accountId);
}