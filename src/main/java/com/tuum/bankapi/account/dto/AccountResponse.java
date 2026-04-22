package com.tuum.bankapi.account.dto;

import java.util.List;
import java.util.UUID;

public record AccountResponse(UUID accountId, UUID customerId, List<BalanceDto> balances) {}
