package com.tuum.bankapi.transaction.dto;

import com.tuum.bankapi.account.model.Currency;
import com.tuum.bankapi.transaction.model.Direction;
import com.tuum.bankapi.transaction.model.Transaction;

import java.math.BigDecimal;
import java.util.UUID;

public record TransactionResponse(
        UUID accountId,
        UUID transactionId,
        BigDecimal amount,
        Currency currency,
        Direction direction,
        String description,
        BigDecimal balanceAfterTransaction
) {
    public static TransactionResponse from(Transaction t) {
        return new TransactionResponse(
                t.getAccountId(),
                t.getId(),
                t.getAmount(),
                t.getCurrency(),
                t.getDirection(),
                t.getDescription(),
                t.getBalanceAfter()
        );
    }
}
