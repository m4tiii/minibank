package pl.rokitowski.minibank.transfer;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import pl.rokitowski.minibank.BaseIntegrationTest;
import pl.rokitowski.minibank.account.Account;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.rokitowski.minibank.AccountBuilder.anAccount;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;


class TransferControllerTest extends BaseIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void shouldReturn400WhenIdempotencyKeyHeaderIsMissing() throws Exception {
        String body = """
                {
                  "fromAccountId": "%s",
                  "toAccountId": "%s",
                  "amount": 10.00
                }
                """.formatted(UUID.randomUUID(), UUID.randomUUID());

        mockMvc.perform(post("/transfers")
                        .with(jwtFor(defaultUser))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturn400WhenIdempotencyKeyHeaderIsNotUUID() throws Exception {
        String body = """
                {
                  "fromAccountId": "%s",
                  "toAccountId": "%s",
                  "amount": 10.00
                }
                """.formatted(UUID.randomUUID(), UUID.randomUUID());

        mockMvc.perform(post("/transfers")
                        .with(jwtFor(defaultUser))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", "abc")
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturn404WhenAccountDoesntExist() throws Exception {
        String body = """
                {
                  "fromAccountId": "%s",
                  "toAccountId": "%s",
                  "amount": 10.00
                }
                """.formatted(UUID.randomUUID(), UUID.randomUUID());

        mockMvc.perform(post("/transfers")
                        .with(jwtFor(defaultUser))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", "38d1c5e6-fb79-4c42-af34-2f4ff4d1794a")
                        .content(body))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturn201WhenValid() throws Exception {

        Account from = save(anAccount().withBalance("1000"));
        Account to = save(anAccount());


        String body = """
                {
                  "fromAccountId": "%s",
                  "toAccountId": "%s",
                  "amount": 10.00
                }
                """.formatted(from.getId(), to.getId());

        mockMvc.perform(post("/transfers")
                        .with(jwtFor(defaultUser))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", "38d1c5e6-fb79-4c42-af34-2f4ff4d1794a")
                        .content(body))
                .andExpect(status().isCreated());

        Account fromReloaded = accountRepository.findById(from.getId()).orElseThrow();
        Account toReloaded = accountRepository.findById(to.getId()).orElseThrow();
        assertThat(fromReloaded.getBalance()).isEqualByComparingTo("990");
        assertThat(toReloaded.getBalance()).isEqualByComparingTo("10");
    }

    @Test
    void shouldReturn422WhenIdempotencyKeyInDBAndContentIsDifferent() throws Exception {
        Account from = save(anAccount().withBalance("1000"));
        Account to = save(anAccount());

        UUID key = UUID.randomUUID();


        String body1 = """
                {
                  "fromAccountId": "%s",
                  "toAccountId": "%s",
                  "amount": 10.00
                }
                """.formatted(from.getId(), to.getId());


        String body2 = """
                {
                  "fromAccountId": "%s",
                  "toAccountId": "%s",
                  "amount": 120.00
                }
                """.formatted(from.getId(), to.getId());

        mockMvc.perform(post("/transfers")
                        .with(jwtFor(defaultUser))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", key)
                        .content(body1))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/transfers")
                        .with(jwtFor(defaultUser))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", key)
                        .content(body2))
                .andExpect(status().isUnprocessableContent());

        Transfer transfer = transferRepository.findByIdempotencyKey(key).orElseThrow();
        assertThat(transferRepository.findAllByIdempotencyKey(key)).hasSize(1);
        assertThat(ledgerEntryRepository.findAllByTransferId(transfer.getId())).hasSize(2);

        Account fromReloaded = accountRepository.findById(from.getId()).orElseThrow();
        Account toReloaded = accountRepository.findById(to.getId()).orElseThrow();
        assertThat(fromReloaded.getBalance()).isEqualByComparingTo("990");
        assertThat(toReloaded.getBalance()).isEqualByComparingTo("10");
    }

    @Test
    void shouldReturnSameTransferWhenIdempotencyKeyInDBAndContentIsSame() throws Exception {
        Account from = save(anAccount().withBalance("1000"));
        Account to = save(anAccount());

        UUID key = UUID.randomUUID();

        String body = """
                {
                  "fromAccountId": "%s",
                  "toAccountId": "%s",
                  "amount": 10.00
                }
                """.formatted(from.getId(), to.getId());


        MvcResult first = mockMvc.perform(post("/transfers")
                        .with(jwtFor(defaultUser))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", key)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        String firstJson = first.getResponse().getContentAsString();
        String firstId = JsonPath.read(firstJson, "$.transferId");

        MvcResult second = mockMvc.perform(post("/transfers")
                        .with(jwtFor(defaultUser))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", key)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        String secondJson = second.getResponse().getContentAsString();
        String secondId = JsonPath.read(secondJson, "$.transferId");

        assertThat(firstId).isEqualTo(secondId);

        Transfer transfer = transferRepository.findByIdempotencyKey(key).orElseThrow();
        assertThat(transferRepository.findAllByIdempotencyKey(key)).hasSize(1);
        assertThat(ledgerEntryRepository.findAllByTransferId(transfer.getId())).hasSize(2);

        Account fromReloaded = accountRepository.findById(from.getId()).orElseThrow();
        Account toReloaded = accountRepository.findById(to.getId()).orElseThrow();
        assertThat(fromReloaded.getBalance()).isEqualByComparingTo("990");
        assertThat(toReloaded.getBalance()).isEqualByComparingTo("10");
    }


}