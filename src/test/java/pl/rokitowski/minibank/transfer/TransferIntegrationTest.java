package pl.rokitowski.minibank.transfer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import pl.rokitowski.minibank.BaseIntegrationTest;
import pl.rokitowski.minibank.account.Account;
import pl.rokitowski.minibank.account.AccountNotFoundException;
import pl.rokitowski.minibank.account.InsufficientFundsException;
import pl.rokitowski.minibank.account.InvalidAmountException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static pl.rokitowski.minibank.AccountBuilder.anAccount;

public class TransferIntegrationTest extends BaseIntegrationTest {

    @MockitoSpyBean
    private LedgerEntryRepository ledgerEntryRepository;

    @Autowired
    private TransferService transferService;

    @Test
    void shouldTransferBetweenAccounts() {
        // Arrange
        Account from = save(anAccount().withBalance("120.00"));
        Account to = save(anAccount());
        BigDecimal amount = new BigDecimal("70.00");

        // Act
        TransferRequest transferRequest = new TransferRequest(from.getId(), to.getId(), amount);
        TransferResponse transferResponse = transferService.transfer(transferRequest, UUID.randomUUID(), defaultUser.getId());

        // Assert
        Account fromReloaded = accountRepository.findById(from.getId()).orElseThrow();
        Account toReloaded = accountRepository.findById(to.getId()).orElseThrow();
        assertThat(fromReloaded.getBalance()).isEqualByComparingTo("50.00");
        assertThat(toReloaded.getBalance()).isEqualByComparingTo("70.00");
        assertThat(transferRepository.count()).isEqualTo(1L);

        List<LedgerEntry> entries = ledgerEntryRepository.findAllByTransferId(transferResponse.transferId());
        assertThat(entries).hasSize(2);
        assertThat(entries)
                .extracting(LedgerEntry::getAccountId, LedgerEntry::getDirection)
                .containsExactlyInAnyOrder(
                        tuple(fromReloaded.getId(), LedgerDirection.DEBIT),
                        tuple(toReloaded.getId(), LedgerDirection.CREDIT)
                );
        assertThat(entries)
                .extracting(LedgerEntry::getAmount)
                .allSatisfy(a -> assertThat(a).isEqualByComparingTo("70.00"));

        assertThat(transferResponse.amount()).isEqualByComparingTo("70.00");
        assertThat(transferResponse.fromAccountId()).isEqualTo(from.getId());
        assertThat(transferResponse.toAccountId()).isEqualTo(to.getId());
    }

    @Test
    void shouldThrowInsufficientBalance() {
        // Arrange
        Account from = save(anAccount().withBalance("60.00"));
        Account to = save(anAccount());
        TransferRequest request = new TransferRequest(from.getId(), to.getId(), new BigDecimal("70.00"));

        // Act & Assert
        assertThrows(InsufficientFundsException.class, () -> transferService.transfer(request, UUID.randomUUID(), defaultUser.getId()));

        assertBalancesAndNoTransactions(from.getId(), "60.00", to.getId(), "0.00");
    }

    @Test
    void shouldThrowWhenTransferringToSameAccount() {
        // Arrange
        Account account = save(anAccount().withBalance("100.00"));
        TransferRequest request = new TransferRequest(account.getId(), account.getId(), new BigDecimal("25.00"));

        // Act & Assert
        assertThrows(SameAccountException.class, () -> transferService.transfer(request, UUID.randomUUID(), defaultUser.getId()));

        Account reloaded = accountRepository.findById(account.getId()).orElseThrow();
        assertThat(reloaded.getBalance()).isEqualByComparingTo("100.00");
        assertThat(transferRepository.count()).isZero();
        assertThat(ledgerEntryRepository.count()).isZero();
    }

    @Test
    void shouldThrowWhenSourceAccountDoesNotExist() {
        // Arrange
        Account to = save(anAccount().withBalance("50.00"));
        UUID missingId = UUID.randomUUID();
        TransferRequest request = new TransferRequest(missingId, to.getId(), new BigDecimal("20.00"));

        // Act & Assert
        assertThrows(AccountNotFoundException.class, () -> transferService.transfer(request, UUID.randomUUID(), defaultUser.getId()));

        Account toReloaded = accountRepository.findById(to.getId()).orElseThrow();
        assertThat(toReloaded.getBalance()).isEqualByComparingTo("50.00");
        assertThat(transferRepository.count()).isZero();
        assertThat(ledgerEntryRepository.count()).isZero();
    }

    @Test
    void shouldThrowWhenTargetAccountDoesNotExist() {
        // Arrange
        Account from = save(anAccount().withBalance("100.00"));
        UUID missingId = UUID.randomUUID();
        TransferRequest request = new TransferRequest(from.getId(), missingId, new BigDecimal("20.00"));

        // Act & Assert
        assertThrows(AccountNotFoundException.class, () -> transferService.transfer(request, UUID.randomUUID(), defaultUser.getId()));

        Account fromReloaded = accountRepository.findById(from.getId()).orElseThrow();
        assertThat(fromReloaded.getBalance()).isEqualByComparingTo("100.00");
        assertThat(transferRepository.count()).isZero();
        assertThat(ledgerEntryRepository.count()).isZero();
    }

    @Test
    void shouldThrowWhenCurrenciesDiffer() {
        // Arrange
        Account from = save(anAccount().withCurrency("PLN").withBalance("100.00"));
        Account to = save(anAccount().withCurrency("EUR").withBalance("10.00"));
        TransferRequest request = new TransferRequest(from.getId(), to.getId(), new BigDecimal("25.00"));

        // Act & Assert
        assertThrows(DifferentCurrencyException.class, () -> transferService.transfer(request, UUID.randomUUID(), defaultUser.getId()));

        assertBalancesAndNoTransactions(from.getId(), "100.00", to.getId(), "10.00");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.00", "-10.00"})
    void shouldThrowWhenAmountIsZeroOrNegative(String invalidAmount) {
        // Arrange
        Account from = save(anAccount().withBalance("100.00"));
        Account to = save(anAccount().withBalance("10.00"));
        TransferRequest request = new TransferRequest(from.getId(), to.getId(), new BigDecimal(invalidAmount));

        // Act & Assert
        assertThrows(InvalidAmountException.class, () -> transferService.transfer(request, UUID.randomUUID(), defaultUser.getId()));

        assertBalancesAndNoTransactions(from.getId(), "100.00", to.getId(), "10.00");
    }

    @Test
    void shouldRollbackEverythingWhenLedgerSaveFails() {
        // Arrange
        Account from = save(anAccount().withBalance("120.00"));
        Account to = save(anAccount());
        TransferRequest request = new TransferRequest(from.getId(), to.getId(), new BigDecimal("70.00"));

        // Act & Assert
        doThrow(new RuntimeException("boom")).when(ledgerEntryRepository).save(any(LedgerEntry.class));

        assertThatThrownBy(() -> transferService.transfer(request, UUID.randomUUID(), defaultUser.getId()))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("boom");

        assertBalancesAndNoTransactions(from.getId(), "120.00", to.getId(), "0.00");
    }

    private void assertBalancesAndNoTransactions(UUID fromId, String expectedFrom, UUID toId, String expectedTo) {
        Account fromReloaded = accountRepository.findById(fromId).orElseThrow();
        Account toReloaded = accountRepository.findById(toId).orElseThrow();
        assertThat(fromReloaded.getBalance()).isEqualByComparingTo(expectedFrom);
        assertThat(toReloaded.getBalance()).isEqualByComparingTo(expectedTo);
        assertThat(transferRepository.count()).isZero();
        assertThat(ledgerEntryRepository.count()).isZero();
    }
}
