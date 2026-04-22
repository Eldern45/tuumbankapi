package com.tuum.bankapi.transaction.model;

import com.tuum.bankapi.account.model.Currency;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Transaction {
    private UUID id;
    private UUID accountId;
    private Currency currency;
    private BigDecimal amount;
    private Direction direction;
    private String description;
    private BigDecimal balanceAfter;
    private OffsetDateTime createdAt;
}
