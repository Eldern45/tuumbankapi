package com.tuum.bankapi.transaction.dto;

import com.tuum.bankapi.account.model.Currency;
import com.tuum.bankapi.transaction.model.Direction;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record CreateTransactionRequest(
        @NotNull @Positive @Digits(integer = 15, fraction = 2) BigDecimal amount,
        @NotNull Currency currency,
        @NotNull Direction direction,
        @NotBlank String description
) {}
