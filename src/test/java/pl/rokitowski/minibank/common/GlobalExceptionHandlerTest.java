package pl.rokitowski.minibank.common;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pl.rokitowski.minibank.account.Account;
import pl.rokitowski.minibank.account.AccountNotFoundException;
import pl.rokitowski.minibank.account.InsufficientFundsException;
import pl.rokitowski.minibank.account.InvalidCurrencyException;
import pl.rokitowski.minibank.transfer.TransferController;
import pl.rokitowski.minibank.transfer.TransferService;

import java.math.BigDecimal;
import java.util.UUID;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TransferController.class)
@AutoConfigureMockMvc
class GlobalExceptionHandlerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    private TransferService transferService;

    private static final UUID FIRST_ACCOUNT_ID = UUID.randomUUID();
    private static final UUID SECOND_ACCOUNT_ID = UUID.randomUUID();
    private static final String KEY = UUID.randomUUID().toString();
    private static final String USER_ID = UUID.randomUUID().toString();

    private static final String VALID_BODY = """
            {
                "fromAccountId": "%s",
                "toAccountId": "%s",
                "amount": 10.00
            }
            """.formatted(FIRST_ACCOUNT_ID, SECOND_ACCOUNT_ID);

    private static final String INVALID_BODY = """
            {
                "fromAccountId": "%s",
                "toAccountId": "%s",
                "amount": -10.00
            }
            """.formatted(FIRST_ACCOUNT_ID, SECOND_ACCOUNT_ID);

    @Test
    void shouldReturn404WhenAccountNotFound() throws Exception{
        when(transferService.transfer(any(), any(), any())).thenThrow(new AccountNotFoundException(UUID.randomUUID()));

        mockMvc.perform(post("/transfers")
                .with(jwt().jwt(j -> j.subject(USER_ID)))
                .header("Idempotency-Key", KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY))
            .andExpect(status().isNotFound())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_FOUND"));
    }

    @Test
    void shouldReturn409WhenVersionConflict() throws Exception{
        when(transferService.transfer(any(), any(), any())).thenThrow(
                new ObjectOptimisticLockingFailureException(Account.class, UUID.randomUUID())
        );

        mockMvc.perform(post("/transfers")
                .with(jwt().jwt(j -> j.subject(USER_ID)))
                .header("Idempotency-Key", KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY))
            .andExpect(status().isConflict())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.code").value("CONCURRENT_MODIFICATION"));
    }

    @Test
    void shouldReturn422WhenInsufficientFunds() throws Exception{
        when(transferService.transfer(any(), any(), any())).thenThrow(
                new InsufficientFundsException(BigDecimal.ZERO, BigDecimal.TEN)
        );

        mockMvc.perform(post("/transfers")
                .with(jwt().jwt(j -> j.subject(USER_ID)))
                        .header("Idempotency-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isUnprocessableContent())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_FUNDS"));
    }

    @Test
    void shouldReturn500WhenUnexpectedError() throws Exception{
        when(transferService.transfer(any(), any(), any())).thenThrow(
                new RuntimeException("SECRET_EXCEPTION")
        );

        mockMvc.perform(post("/transfers")
                .with(jwt().jwt(j -> j.subject(USER_ID)))
                        .header("Idempotency-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(content().string(not(containsString("SECRET_EXCEPTION"))));
    }

    @Test
    void shouldReturn400WhenInvalidCurrency() throws Exception{
        when(transferService.transfer(any(), any(), any())).thenThrow(
                new InvalidCurrencyException("XYZ")
        );

        mockMvc.perform(post("/transfers")
                .with(jwt().jwt(j -> j.subject(USER_ID)))
                        .header("Idempotency-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_CURRENCY"));
    }

    @Test
    void shouldReturn400WhenValidationFails() throws Exception{

        mockMvc.perform(post("/transfers")
                .with(jwt().jwt(j -> j.subject(USER_ID)))
                        .header("Idempotency-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(INVALID_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.amount").exists());
    }


}