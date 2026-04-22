package com.tuum.bankapi.account.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Balance {
    private UUID id;
    private UUID accountId;
    private Currency currency;
    private BigDecimal available;
}
