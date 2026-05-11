package com.tuum.bankapi.transaction;

import com.tuum.bankapi.account.AccountMapper;
import com.tuum.bankapi.account.BalanceMapper;
import com.tuum.bankapi.account.model.Balance;
import com.tuum.bankapi.config.RabbitConfig;
import com.tuum.bankapi.error.exceptions.AccountNotFoundException;
import com.tuum.bankapi.error.exceptions.InsufficientFundsException;
import com.tuum.bankapi.error.exceptions.InvalidCurrencyException;
import com.tuum.bankapi.messaging.events.BalanceUpdatedEvent;
import com.tuum.bankapi.messaging.events.TransactionCreatedEvent;
import com.tuum.bankapi.messaging.outbox.OutboxRecorder;
import com.tuum.bankapi.transaction.dto.CreateTransactionRequest;
import com.tuum.bankapi.transaction.dto.TransactionResponse;
import com.tuum.bankapi.transaction.model.Direction;
import com.tuum.bankapi.transaction.model.Transaction;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionService {

    private final AccountMapper accountMapper;
    private final BalanceMapper balanceMapper;
    private final TransactionMapper transactionMapper;
    private final OutboxRecorder outbox;

    @Transactional
    public TransactionResponse create(UUID accountId, CreateTransactionRequest req) {
        log.info("Creating transaction accountId={} direction={} amount={} {}",
                accountId, req.direction(), req.amount(), req.currency());
        accountMapper.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));

        Balance balance = balanceMapper.selectForUpdate(accountId, req.currency())
                .orElseThrow(() -> new InvalidCurrencyException(
                        "Account has no balance in currency " + req.currency()));

        BigDecimal amount = req.amount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal newAvailable = req.direction() == Direction.IN
                ? balance.getAvailable().add(amount)
                : balance.getAvailable().subtract(amount);

        if (req.direction() == Direction.OUT && newAvailable.signum() < 0) {
            throw new InsufficientFundsException(
                    "Insufficient funds: available=" + balance.getAvailable() +
                            " " + balance.getCurrency() + ", requested=" + amount);
        }

        balanceMapper.updateAvailable(balance.getId(), newAvailable);

        Transaction tx = Transaction.builder()
                .accountId(accountId)
                .currency(req.currency())
                .amount(amount)
                .direction(req.direction())
                .description(req.description())
                .balanceAfter(newAvailable)
                .build();
        transactionMapper.insert(tx);

        outbox.record(RabbitConfig.TRANSACTION_CREATED_RK, TransactionCreatedEvent.of(
                accountId, tx.getId(), amount, req.currency(), req.direction(),
                req.description(), newAvailable));
        outbox.record(RabbitConfig.BALANCE_UPDATED_RK, BalanceUpdatedEvent.of(
                accountId, balance.getId(), balance.getCurrency(), newAvailable));

        log.info("Transaction created id={} accountId={} newBalance={} {}",
                tx.getId(), accountId, newAvailable, balance.getCurrency());
        return TransactionResponse.from(tx);
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> list(UUID accountId) {
        log.debug("Listing transactions accountId={}", accountId);
        accountMapper.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
        return transactionMapper.findByAccountId(accountId).stream()
                .map(TransactionResponse::from).toList();
    }
}
