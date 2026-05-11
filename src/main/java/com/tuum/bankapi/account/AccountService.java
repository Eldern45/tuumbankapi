package com.tuum.bankapi.account;

import com.tuum.bankapi.account.dto.AccountResponse;
import com.tuum.bankapi.account.dto.BalanceDto;
import com.tuum.bankapi.account.dto.CreateAccountRequest;
import com.tuum.bankapi.account.model.Account;
import com.tuum.bankapi.account.model.Balance;
import com.tuum.bankapi.account.model.Currency;
import com.tuum.bankapi.config.RabbitConfig;
import com.tuum.bankapi.error.exceptions.AccountNotFoundException;
import com.tuum.bankapi.messaging.events.AccountCreatedEvent;
import com.tuum.bankapi.messaging.outbox.OutboxRecorder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountMapper accountMapper;
    private final BalanceMapper balanceMapper;
    private final OutboxRecorder outbox;

    @Transactional
    public AccountResponse create(CreateAccountRequest req) {
        log.info("Creating account for customerId={} country={} currencies={}",
                req.customerId(), req.country(), req.currencies());
        LinkedHashSet<Currency> unique = new LinkedHashSet<>(req.currencies());

        Account account = Account.builder()
                .customerId(req.customerId())
                .country(req.country())
                .build();
        accountMapper.insert(account);

        List<BalanceDto> balances = unique.stream().map(currency -> {
            Balance b = Balance.builder()
                    .accountId(account.getId())
                    .currency(currency)
                    .available(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                    .build();
            balanceMapper.insert(b);
            return BalanceDto.from(b);
        }).toList();

        outbox.record(RabbitConfig.ACCOUNT_CREATED_RK, AccountCreatedEvent.of(
                account.getId(), account.getCustomerId(), account.getCountry(), balances));

        log.info("Account created id={} customerId={}", account.getId(), account.getCustomerId());
        return new AccountResponse(account.getId(), account.getCustomerId(), balances);
    }

    @Transactional(readOnly = true)
    public AccountResponse get(UUID accountId) {
        log.debug("Fetching account id={}", accountId);
        Account account = accountMapper.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
        List<BalanceDto> balances = balanceMapper.findByAccountId(accountId).stream()
                .map(BalanceDto::from).toList();
        return new AccountResponse(account.getId(), account.getCustomerId(), balances);
    }
}
