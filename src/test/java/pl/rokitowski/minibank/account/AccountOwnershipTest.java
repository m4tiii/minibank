package pl.rokitowski.minibank.account;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import pl.rokitowski.minibank.BaseIntegrationTest;
import pl.rokitowski.minibank.common.ErrorCode;
import pl.rokitowski.minibank.user.User;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.rokitowski.minibank.AccountBuilder.anAccount;

class AccountOwnershipTest extends BaseIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void userBCannotReadOrModifyUserAAccount() throws Exception {
        User userA = saveUser("alice@minibank.pl");
        User userB = saveUser("bob@minibank.pl");
        Account accountA = save(anAccount().withOwnerId(userA.getId()).withBalance("500.00"));

        // GET /accounts/{id} -> 404 (nie 403!)
        mockMvc.perform(get("/accounts/{id}", accountA.getId())
                        .with(jwtFor(userB)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.ACCOUNT_NOT_FOUND.name()));

        // POST /accounts/{id}/deposits -> 404
        mockMvc.perform(post("/accounts/{id}/deposits", accountA.getId())
                        .with(jwtFor(userB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount": 100.00}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.ACCOUNT_NOT_FOUND.name()));

        // POST /accounts/{id}/withdrawals -> 404
        mockMvc.perform(post("/accounts/{id}/withdrawals", accountA.getId())
                        .with(jwtFor(userB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount": 50.00}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.ACCOUNT_NOT_FOUND.name()));

        // GET /accounts/{id}/transactions -> 404
        mockMvc.perform(get("/accounts/{id}/transactions", accountA.getId())
                        .with(jwtFor(userB)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.ACCOUNT_NOT_FOUND.name()));

        Account reloaded = accountRepository.findById(accountA.getId()).orElseThrow();
        assertThat(reloaded.getBalance()).isEqualByComparingTo("500.00");
    }

    @Test
    void userBCannotTransferFromUserAAccount() throws Exception {
        User userA = saveUser("alice@minibank.pl");
        User userB = saveUser("bob@minibank.pl");
        Account accountA = save(anAccount().withOwnerId(userA.getId()).withBalance("500.00"));
        Account accountB = save(anAccount().withOwnerId(userB.getId()).withBalance("100.00"));

        String body = """
                {
                  "fromAccountId": "%s",
                  "toAccountId": "%s",
                  "amount": 200.00
                }
                """.formatted(accountA.getId(), accountB.getId());

        mockMvc.perform(post("/transfers")
                        .with(jwtFor(userB))
                        .header("Idempotency-Key", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.ACCOUNT_NOT_FOUND.name()));

        assertThat(accountRepository.findById(accountA.getId()).orElseThrow().getBalance())
                .isEqualByComparingTo("500.00");
        assertThat(accountRepository.findById(accountB.getId()).orElseThrow().getBalance())
                .isEqualByComparingTo("100.00");
    }

    @Test
    void userBCanTransferFromOwnAccountToUserAAccount() throws Exception {
        User userA = saveUser("alice@minibank.pl");
        User userB = saveUser("bob@minibank.pl");
        Account accountA = save(anAccount().withOwnerId(userA.getId()).withBalance("100.00"));
        Account accountB = save(anAccount().withOwnerId(userB.getId()).withBalance("300.00"));

        String body = """
                {
                  "fromAccountId": "%s",
                  "toAccountId": "%s",
                  "amount": 150.00
                }
                """.formatted(accountB.getId(), accountA.getId());

        mockMvc.perform(post("/transfers")
                        .with(jwtFor(userB))
                        .header("Idempotency-Key", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        assertThat(accountRepository.findById(accountB.getId()).orElseThrow().getBalance())
                .isEqualByComparingTo("150.00");
        assertThat(accountRepository.findById(accountA.getId()).orElseThrow().getBalance())
                .isEqualByComparingTo("250.00");
    }

    @Test
    void getMeAccountsReturnsOnlyLoggedInUserAccounts() throws Exception {
        User userA = saveUser("alice@minibank.pl");
        User userB = saveUser("bob@minibank.pl");
        Account accA1 = save(anAccount().withOwnerId(userA.getId()).withCurrency("PLN"));
        Account accA2 = save(anAccount().withOwnerId(userA.getId()).withCurrency("EUR"));
        Account accB1 = save(anAccount().withOwnerId(userB.getId()).withCurrency("USD"));

        mockMvc.perform(get("/me/accounts")
                        .with(jwtFor(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get("/me/accounts")
                        .with(jwtFor(userB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(accB1.getId().toString()))
                .andExpect(jsonPath("$[0].currency").value("USD"));
    }
}
