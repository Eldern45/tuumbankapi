package com.tuum.bankapi.account.dto;

import com.tuum.bankapi.account.model.Balance;
import com.tuum.bankapi.account.model.Currency;

import java.math.BigDecimal;

public record BalanceDto(BigDecimal availableAmount, Currency currency) {
    public static BalanceDto from(Balance b) {
        return new BalanceDto(b.getAvailable(), b.getCurrency());
    }
}
