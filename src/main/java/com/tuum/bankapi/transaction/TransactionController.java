package com.tuum.bankapi.transaction;

import com.tuum.bankapi.transaction.dto.CreateTransactionRequest;
import com.tuum.bankapi.transaction.dto.TransactionResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/accounts/{accountId}/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse create(@PathVariable UUID accountId,
                                      @Valid @RequestBody CreateTransactionRequest req) {
        return transactionService.create(accountId, req);
    }

    @GetMapping
    public List<TransactionResponse> list(@PathVariable UUID accountId) {
        return transactionService.list(accountId);
    }
}
