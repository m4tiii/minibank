package pl.rokitowski.minibank.transfer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import pl.rokitowski.minibank.TestcontainersConfiguration;
import pl.rokitowski.minibank.account.Account;
import pl.rokitowski.minibank.account.AccountRepository;
import pl.rokitowski.minibank.account.InsufficientFundsException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;


@SpringBootTest
@Import(TestcontainersConfiguration.class)
public class TransferIntegrationTest {


    @Autowired
    private AccountRepository accountRepository;
    @MockitoSpyBean
    private LedgerEntryRepository ledgerEntryRepository;
    @Autowired
    private TransferRepository transferRepository;
    @Autowired
    private TransferService transferService;

    @BeforeEach
    void setup() {
        ledgerEntryRepository.deleteAll();
        transferRepository.deleteAll();
        accountRepository.deleteAll();
    }

    @Test
    void shouldTransferBetweenAccounts() {

        //Arrange
        Account from = new Account("PLN");
        from.deposit(new BigDecimal("120.00"));
        from = accountRepository.save(from);
        Account to = accountRepository.save(new Account("PLN"));
        BigDecimal amount = new BigDecimal("70.00");

        //Act
        TransferRequest transferRequest = new TransferRequest(from.getId(), to.getId(), amount);
        TransferResponse transferResponse = transferService.transfer(transferRequest, UUID.randomUUID());

        //Assert
        Account fromReloaded = accountRepository.findById(from.getId()).orElseThrow();
        Account toReloaded = accountRepository.findById(to.getId()).orElseThrow();
        assertThat(fromReloaded.getBalance()).isEqualByComparingTo(new BigDecimal("50"));
        assertThat(toReloaded.getBalance()).isEqualByComparingTo(new BigDecimal("70"));

        assertThat(transferRepository.count()).isEqualTo(1L);

        List<LedgerEntry> accountsLedgerEntry = ledgerEntryRepository.findAllByTransferId(transferResponse.transferId());

        assertThat(accountsLedgerEntry)
                .extracting(LedgerEntry::getAccountId, LedgerEntry::getDirection)
                .containsExactlyInAnyOrder(
                        tuple(fromReloaded.getId(), LedgerDirection.DEBIT),
                        tuple(toReloaded.getId(), LedgerDirection.CREDIT)
                );

        assertThat(accountsLedgerEntry)
                .extracting(LedgerEntry::getAmount)
                .allSatisfy(a -> assertThat(a).isEqualByComparingTo("70"));

        assertThat(accountsLedgerEntry).hasSize(2);

        assertThat(transferResponse.amount()).isEqualByComparingTo(new BigDecimal("70"));
        assertThat(transferResponse.fromAccountId()).isEqualTo(from.getId());
        assertThat(transferResponse.toAccountId()).isEqualTo(to.getId());

        assertThat(fromReloaded.getBalance().add(toReloaded.getBalance())).isEqualByComparingTo(new BigDecimal("120"));
    }

    @Test
    void shouldThrowInsufficientBalance() {

        //Arrange
        Account from = new Account("PLN");
        from.deposit(new BigDecimal("60.00"));
        from = accountRepository.save(from);
        Account to = accountRepository.save(new Account("PLN"));
        BigDecimal amount = new BigDecimal("70.00");

        //Act & assert
        TransferRequest transferRequest = new TransferRequest(from.getId(), to.getId(), amount);
        assertThrows(InsufficientFundsException.class, () -> transferService.transfer(transferRequest, UUID.randomUUID()));


        Account fromReloaded = accountRepository.findById(from.getId()).orElseThrow();
        Account toReloaded = accountRepository.findById(to.getId()).orElseThrow();
        assertThat(fromReloaded.getBalance()).isEqualByComparingTo("60");
        assertThat(toReloaded.getBalance()).isZero();

        assertThat(transferRepository.count()).isZero();

        assertThat(ledgerEntryRepository.findAll()).isEmpty();

        assertThat(fromReloaded.getBalance().add(toReloaded.getBalance())).isEqualByComparingTo("60");
    }

    @Test
    void shouldRollbackEverythingWhenLedgerSaveFails(){

        //Arrange
        Account from = new Account("PLN");
        from.deposit(new BigDecimal("120.00"));
        from = accountRepository.save(from);
        Account to = accountRepository.save(new Account("PLN"));
        BigDecimal amount = new BigDecimal("70.00");

        //Act & Assert
        TransferRequest transferRequest = new TransferRequest(from.getId(), to.getId(), amount);
        doThrow(new RuntimeException("boom")).when(ledgerEntryRepository).save(any(LedgerEntry.class));

        assertThatThrownBy(() -> transferService.transfer(transferRequest, UUID.randomUUID()))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("boom");

        Account fromReloaded = accountRepository.findById(from.getId()).orElseThrow();
        Account toReloaded = accountRepository.findById(to.getId()).orElseThrow();
        assertThat(fromReloaded.getBalance()).isEqualByComparingTo("120");
        assertThat(toReloaded.getBalance()).isZero();

        assertThat(transferRepository.count()).isZero();
        assertThat(ledgerEntryRepository.count()).isZero();
    }



}
