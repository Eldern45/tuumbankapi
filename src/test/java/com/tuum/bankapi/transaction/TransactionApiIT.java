package com.tuum.bankapi.transaction;

import com.tuum.bankapi.IntegrationTestBase;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TransactionApiIT extends IntegrationTestBase {

    private UUID accountId;

    @BeforeEach
    void setUp() throws Exception {
        UUID customerId = UUID.randomUUID();
        String body = """
                {"customerId":"%s","country":"EE","currencies":["EUR","USD"]}
                """.formatted(customerId);
        String response = mockMvc.perform(post("/accounts").contentType(APPLICATION_JSON).content(body))
                .andReturn().getResponse().getContentAsString();
        accountId = UUID.fromString(objectMapper.readTree(response).get("accountId").asText());
    }

    @Test
    void inTransactionIncreasesBalance() throws Exception {
        String body = """
                {"amount":"100.50","currency":"EUR","direction":"IN","description":"deposit"}
                """;
        mockMvc.perform(post("/accounts/" + accountId + "/transactions")
                        .contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountId").value(accountId.toString()))
                .andExpect(jsonPath("$.transactionId").exists())
                .andExpect(jsonPath("$.amount").value(100.50))
                .andExpect(jsonPath("$.currency").value("EUR"))
                .andExpect(jsonPath("$.direction").value("IN"))
                .andExpect(jsonPath("$.description").value("deposit"))
                .andExpect(jsonPath("$.balanceAfterTransaction").value(100.50));
    }

    @Test
    void outTransactionDecreasesBalance() throws Exception {
        mockMvc.perform(post("/accounts/" + accountId + "/transactions")
                .contentType(APPLICATION_JSON)
                .content("""
                        {"amount":"200.00","currency":"EUR","direction":"IN","description":"deposit"}
                        """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/accounts/" + accountId + "/transactions")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"amount":"80.00","currency":"EUR","direction":"OUT","description":"withdraw"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountId").value(accountId.toString()))
                .andExpect(jsonPath("$.transactionId").exists())
                .andExpect(jsonPath("$.amount").value(80.00))
                .andExpect(jsonPath("$.currency").value("EUR"))
                .andExpect(jsonPath("$.direction").value("OUT"))
                .andExpect(jsonPath("$.description").value("withdraw"))
                .andExpect(jsonPath("$.balanceAfterTransaction").value(120.00));
    }

    @Test
    void outTransactionInsufficientFundsReturns409() throws Exception {
        mockMvc.perform(post("/accounts/" + accountId + "/transactions")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"amount":"50.00","currency":"EUR","direction":"OUT","description":"bye"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Insufficient Funds"));
    }

    @Test
    void currencyWithoutBalanceReturns400() throws Exception {
        mockMvc.perform(post("/accounts/" + accountId + "/transactions")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"amount":"10.00","currency":"GBP","direction":"IN","description":"deposit"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid Currency"));
    }

    @Test
    void unknownCurrencyEnumReturns400WithAllowedValues() throws Exception {
        mockMvc.perform(post("/accounts/" + accountId + "/transactions")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"amount":"10.00","currency":"BTC","direction":"IN","description":"deposit"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid Request"))
                .andExpect(jsonPath("$.message").value(Matchers.containsString("BTC")))
                .andExpect(jsonPath("$.message").value(Matchers.containsString("EUR")));
    }

    @Test
    void negativeAmountReturns400() throws Exception {
        mockMvc.perform(post("/accounts/" + accountId + "/transactions")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"amount":"-10.00","currency":"EUR","direction":"IN","description":"bad"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void zeroAmountReturns400() throws Exception {
        mockMvc.perform(post("/accounts/" + accountId + "/transactions")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"amount":"0","currency":"EUR","direction":"IN","description":"bad"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void blankDescriptionReturns400() throws Exception {
        mockMvc.perform(post("/accounts/" + accountId + "/transactions")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"amount":"10.00","currency":"EUR","direction":"IN","description":""}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidDirectionReturns400WithAllowedValues() throws Exception {
        mockMvc.perform(post("/accounts/" + accountId + "/transactions")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"amount":"10.00","currency":"EUR","direction":"SIDEWAYS","description":"x"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid Request"))
                .andExpect(jsonPath("$.message").value(Matchers.containsString("SIDEWAYS")))
                .andExpect(jsonPath("$.message").value(Matchers.containsString("IN")));
    }

    @Test
    void transactionOnMissingAccountReturns404() throws Exception {
        mockMvc.perform(post("/accounts/" + UUID.randomUUID() + "/transactions")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"amount":"10.00","currency":"EUR","direction":"IN","description":"x"}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void listTransactionsReturnsAllForAccount() throws Exception {
        mockMvc.perform(post("/accounts/" + accountId + "/transactions")
                .contentType(APPLICATION_JSON)
                .content("""
                        {"amount":"10.00","currency":"EUR","direction":"IN","description":"d1"}
                        """))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/accounts/" + accountId + "/transactions")
                .contentType(APPLICATION_JSON)
                .content("""
                        {"amount":"5.00","currency":"EUR","direction":"OUT","description":"d2"}
                        """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/accounts/" + accountId + "/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].description").value("d1"))
                .andExpect(jsonPath("$[1].description").value("d2"));
    }

    @Test
    void listTransactionsReturnsEmptyListWhenNoneExist() throws Exception {
        mockMvc.perform(get("/accounts/" + accountId + "/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void listTransactionsOnMissingAccountReturns404() throws Exception {
        mockMvc.perform(get("/accounts/" + UUID.randomUUID() + "/transactions"))
                .andExpect(status().isNotFound());
    }
}
