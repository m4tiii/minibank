package pl.rokitowski.minibank.account;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import pl.rokitowski.minibank.BaseIntegrationTest;
import pl.rokitowski.minibank.common.ErrorCode;
import pl.rokitowski.minibank.transfer.TransferRequest;
import pl.rokitowski.minibank.transfer.TransferService;

import java.math.BigDecimal;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static pl.rokitowski.minibank.AccountBuilder.anAccount;

@AutoConfigureMockMvc
class AccountControllerTest extends BaseIntegrationTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    private TransferService transferService;

    @Test
    public void shouldReturn100PageSize() throws Exception {
        Account account = save(anAccount());
        mockMvc.perform(get("/accounts/{id}/transactions", account.getId())
                        .with(jwtFor(defaultUser))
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
                        .with(jwtFor(defaultUser))
                        .param("page", "0")
                        .param("size", "10")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.ACCOUNT_NOT_FOUND.toString()))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

    }

    @Test
    void shouldReturnProperPage() throws Exception {
        Account accountFrom = save(anAccount().withBalance("1000"));
        Account accountTo = save(anAccount());

        for (int i = 0; i < 25; i++) {
            transferService.transfer(
                    new TransferRequest(
                            accountFrom.getId(),
                            accountTo.getId(),
                            new BigDecimal(i + 1)),
                    UUID.randomUUID(),
                    defaultUser.getId()
            );
            Thread.sleep(100);
        }

        mockMvc.perform(get("/accounts/{id}/transactions", accountFrom.getId())
                        .with(jwtFor(defaultUser))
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