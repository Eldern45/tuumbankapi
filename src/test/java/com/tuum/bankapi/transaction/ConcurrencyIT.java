package com.tuum.bankapi.transaction;

import com.tuum.bankapi.IntegrationTestBase;
import com.tuum.bankapi.account.dto.CreateAccountRequest;
import com.tuum.bankapi.account.model.Currency;
import com.tuum.bankapi.transaction.dto.CreateTransactionRequest;
import com.tuum.bankapi.transaction.model.Direction;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class ConcurrencyIT extends IntegrationTestBase {

    @Autowired
    com.tuum.bankapi.account.AccountService accountService;
    @Autowired
    TransactionService transactionService;
    @Autowired
    JdbcTemplate jdbc;

    @Test
    void concurrentOutTransactionsNeverOverdraw() throws Exception {
        var created = accountService.create(new CreateAccountRequest(
                UUID.randomUUID(), "EE", List.of(Currency.EUR)));
        UUID accountId = created.accountId();

        transactionService.create(accountId, new CreateTransactionRequest(
                new BigDecimal("1000.00"), Currency.EUR, Direction.IN, "fund"));

        int threads = 20;
        BigDecimal perTx = new BigDecimal("100.00");
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger ok = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                    transactionService.create(accountId, new CreateTransactionRequest(
                            perTx, Currency.EUR, Direction.OUT, "concurrent"));
                    ok.incrementAndGet();
                } catch (RuntimeException | InterruptedException e) {
                    rejected.incrementAndGet();
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        done.await(30, TimeUnit.SECONDS);
        pool.shutdown();

        BigDecimal available = jdbc.queryForObject(
                "SELECT available FROM balance WHERE account_id = ? AND currency = 'EUR'",
                BigDecimal.class, accountId);

        assertThat(ok.get()).isEqualTo(10);
        assertThat(rejected.get()).isEqualTo(10);
        assertThat(available).isEqualByComparingTo("0.0000");
    }
}
