package com.tuum.bankapi.account;

import com.tuum.bankapi.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AccountApiIT extends IntegrationTestBase {

    @Test
    void createAccountReturnsAccountWithBalances() throws Exception {
        UUID customerId = UUID.randomUUID();
        String body = """
                {"customerId":"%s","country":"EE","currencies":["EUR","USD"]}
                """.formatted(customerId);

        mockMvc.perform(post("/accounts").contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountId").exists())
                .andExpect(jsonPath("$.customerId").value(customerId.toString()))
                .andExpect(jsonPath("$.balances.length()").value(2))
                .andExpect(jsonPath("$.balances[0].currency").value("EUR"))
                .andExpect(jsonPath("$.balances[0].availableAmount").value(0.0))
                .andExpect(jsonPath("$.balances[1].currency").value("USD"))
                .andExpect(jsonPath("$.balances[1].availableAmount").value(0.0));
    }

    @Test
    void createAccountInvalidCurrencyReturns400() throws Exception {
        UUID customerId = UUID.randomUUID();
        String body = """
                {"customerId":"%s","country":"EE","currencies":["BTC"]}
                """.formatted(customerId);

        mockMvc.perform(post("/accounts").contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void createAccountMissingFieldsReturns400() throws Exception {
        String body = """
                {"customerId":null,"country":"","currencies":[]}
                """;

        mockMvc.perform(post("/accounts").contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));
    }

    @Test
    void getAccountReturnsAccount() throws Exception {
        UUID customerId = UUID.randomUUID();
        String createBody = """
                {"customerId":"%s","country":"EE","currencies":["EUR"]}
                """.formatted(customerId);
        String response = mockMvc.perform(post("/accounts").contentType(APPLICATION_JSON).content(createBody))
                .andReturn().getResponse().getContentAsString();
        String accountId = objectMapper.readTree(response).get("accountId").asText();

        mockMvc.perform(get("/accounts/" + accountId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountId").value(accountId))
                .andExpect(jsonPath("$.customerId").value(customerId.toString()))
                .andExpect(jsonPath("$.balances[0].currency").value("EUR"));
    }

    @Test
    void getAccountNotFoundReturns404() throws Exception {
        mockMvc.perform(get("/accounts/" + UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void invalidUuidPathVariableReturns400() throws Exception {
        mockMvc.perform(get("/accounts/not-a-valid-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid Request"));
    }

    @Test
    void malformedJsonBodyReturns400() throws Exception {
        mockMvc.perform(post("/accounts")
                        .contentType(APPLICATION_JSON)
                        .content("{this is not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid Request"));
    }

    @Test
    void createAccountDeduplicatesCurrencies() throws Exception {
        UUID customerId = UUID.randomUUID();
        String body = """
                {"customerId":"%s","country":"EE","currencies":["EUR","EUR","USD"]}
                """.formatted(customerId);

        mockMvc.perform(post("/accounts").contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balances.length()").value(2));
    }
}
