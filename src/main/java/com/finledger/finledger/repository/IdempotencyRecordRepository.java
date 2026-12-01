package com.finledger.finledger.repository;

import com.finledger.finledger.entity.IdempotencyRecord;
import com.finledger.finledger.entity.IdempotencyOperation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IdempotencyRecordRepository
        extends JpaRepository<IdempotencyRecord, Long> {

    Optional<IdempotencyRecord>
    findByUser_IdAndOperationTypeAndIdempotencyKey(
            Long userId,
            IdempotencyOperation operationType,
            String idempotencyKey
    );
}