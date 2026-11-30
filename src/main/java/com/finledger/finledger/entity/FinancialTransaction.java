package com.finledger.finledger.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "financial_transactions")
public class FinancialTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_account_id", nullable = false)
    private Account sourceAccount;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destination_account_id", nullable = false)
    private Account destinationAccount;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "initiated_by_user_id", nullable = false)
    private User initiatedByUser;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reverses_transaction_id", unique = true)
    private FinancialTransaction reversesTransaction;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false)
    private TransactionType transactionType;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected FinancialTransaction() {
    }

    public FinancialTransaction(
            Account sourceAccount,
            Account destinationAccount,
            User initiatedByUser,
            TransactionType transactionType,
            BigDecimal amount,
            String currency
    ) {
        this.sourceAccount = sourceAccount;
        this.destinationAccount = destinationAccount;
        this.initiatedByUser = initiatedByUser;
        this.transactionType = transactionType;
        this.amount = amount;
        this.currency = currency;
        this.status = TransactionStatus.POSTED;
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Account getSourceAccount() {
        return sourceAccount;
    }

    public Account getDestinationAccount() {
        return destinationAccount;
    }

    public User getInitiatedByUser() {
        return initiatedByUser;
    }

    public FinancialTransaction getReversesTransaction() {
        return reversesTransaction;
    }

    public TransactionType getTransactionType() {
        return transactionType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void markReversed() {
        this.status = TransactionStatus.REVERSED;
    }

    public void setReversesTransaction(FinancialTransaction reversesTransaction) {
        this.reversesTransaction = reversesTransaction;
    }
}
