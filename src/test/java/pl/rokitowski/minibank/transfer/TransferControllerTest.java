package pl.rokitowski.minibank.transfer;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import pl.rokitowski.minibank.TestcontainersConfiguration;
import pl.rokitowski.minibank.account.Account;
import pl.rokitowski.minibank.account.AccountRepository;
import pl.rokitowski.minibank.account.AccountService;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@SpringBootTest
@Import(TestcontainersConfiguration.class)
@AutoConfigureMockMvc
class TransferControllerTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private AccountService accountService;
    @Autowired
    private TransferRepository transferRepository;
    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    @BeforeEach
    void setUp(){
        ledgerEntryRepository.deleteAll();
        transferRepository.deleteAll();
        accountRepository.deleteAll();
    }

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
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", "38d1c5e6-fb79-4c42-af34-2f4ff4d1794a")
                        .content(body))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturn201WhenValid() throws Exception {

        Account from = new Account("PLN");
        Account to = new Account("PLN");
        accountRepository.save(from);
        accountRepository.save(to);
        accountService.deposit(from.getId(), new BigDecimal("1000"));


        String body = """
                {
                  "fromAccountId": "%s",
                  "toAccountId": "%s",
                  "amount": 10.00
                }
                """.formatted(from.getId(), to.getId());

        mockMvc.perform(post("/transfers")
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
    void shouldReturn422WhenIdempotencyKeyInDBAndContentIsDifferent() throws Exception{
        Account from = new Account("PLN");
        Account to = new Account("PLN");
        accountRepository.save(from);
        accountRepository.save(to);
        accountService.deposit(from.getId(), new BigDecimal("1000"));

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
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", key)
                        .content(body1))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/transfers")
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
    void shouldReturnSameTransferWhenIdempotencyKeyInDBAndContentIsSame() throws Exception{
        Account from = new Account("PLN");
        Account to = new Account("PLN");
        accountRepository.save(from);
        accountRepository.save(to);
        accountService.deposit(from.getId(), new BigDecimal("1000"));

        UUID key = UUID.randomUUID();

        String body = """
                {
                  "fromAccountId": "%s",
                  "toAccountId": "%s",
                  "amount": 10.00
                }
                """.formatted(from.getId(), to.getId());


        MvcResult first = mockMvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", key)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        String firstJson = first.getResponse().getContentAsString();
        String firstId = JsonPath.read(firstJson, "$.transferId");

        MvcResult second = mockMvc.perform(post("/transfers")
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