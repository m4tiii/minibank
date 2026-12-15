package pl.rokitowski.minibank.account;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import pl.rokitowski.minibank.TestcontainersConfiguration;
import pl.rokitowski.minibank.common.ErrorCode;
import pl.rokitowski.minibank.transfer.LedgerEntryRepository;
import pl.rokitowski.minibank.transfer.TransferRepository;
import pl.rokitowski.minibank.transfer.TransferRequest;
import pl.rokitowski.minibank.transfer.TransferService;

import java.math.BigDecimal;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@AutoConfigureMockMvc
class AccountControllerTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;
    @Autowired
    private TransferRepository transferRepository;
    @Autowired
    private TransferService transferService;

    @BeforeEach
    void setUp(){
        ledgerEntryRepository.deleteAll();
        transferRepository.deleteAll();
        accountRepository.deleteAll();
    }

    @Test
    public void shouldReturn100PageSize() throws Exception {
        Account account = new Account("PLN");
        accountRepository.save(account);
        mockMvc.perform(get("/accounts/{id}/transactions", account.getId())
                .param("page", "0")
                .param("size", "500")
                .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.size").value(100));
    }

    @Test
    public void shouldThrowWhenAccountIsNotFound() throws Exception {
        UUID randomUuid = UUID.randomUUID();

        mockMvc.perform(get("/accounts/{id}/transactions", randomUuid)
                .param("page", "0")
                .param("size", "10")
                .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value(ErrorCode.ACCOUNT_NOT_FOUND.toString()))
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

    }

    @Test
    void shouldReturnProperPage() throws Exception {
        Account accountFrom = new Account("PLN");
        Account accountTo = new Account("PLN");
        accountFrom.deposit(new BigDecimal("1000"));
        accountRepository.save(accountFrom);
        accountRepository.save(accountTo);

        for (int i = 0; i < 25; i++) {
            transferService.transfer(
                    new TransferRequest(
                            accountFrom.getId(),
                            accountTo.getId(),
                            new BigDecimal(i+1)),
                    UUID.randomUUID()
            );
            Thread.sleep(100);
        }

        mockMvc.perform(get("/accounts/{id}/transactions", accountFrom.getId())
                .param("page", "1")
                .param("size", "10")
                .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(25))
                .andExpect(jsonPath("$.content", hasSize(10)))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.number").value(1))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.content[0].amount").value(15))
                .andExpect(jsonPath("$.content[9].amount").value(6));
    }
}