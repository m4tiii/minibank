package pl.rokitowski.minibank.transfer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pl.rokitowski.minibank.account.InvalidAmountException;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LedgerEntryTest {

    private final UUID accountId = UUID.randomUUID();
    private final UUID transferId = UUID.randomUUID();

    @Test
    void shouldCreateEntryWithValidData() {
        LedgerEntry entry = new LedgerEntry(accountId, transferId, new BigDecimal("70.00"), LedgerDirection.DEBIT);

        assertThat(entry.getAccountId()).isEqualTo(accountId);
        assertThat(entry.getTransferId()).isEqualTo(transferId);
        assertThat(entry.getAmount()).isEqualByComparingTo("70.00");
        assertThat(entry.getDirection()).isEqualTo(LedgerDirection.DEBIT);
        assertThat(entry.getCreatedAt()).isNotNull();
    }

    @Test
    void shouldCreateCreditEntry() {
        LedgerEntry entry = new LedgerEntry(accountId, transferId, new BigDecimal("1.00"), LedgerDirection.CREDIT);

        assertThat(entry.getDirection()).isEqualTo(LedgerDirection.CREDIT);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-5", "10.001"})
    void shouldThrowForInvalidAmount(String amount) {
        assertThrows(InvalidAmountException.class,
                () -> new LedgerEntry(accountId, transferId, new BigDecimal(amount), LedgerDirection.DEBIT));
    }

    @Test
    void shouldThrowForNullAmount() {
        assertThrows(InvalidAmountException.class,
                () -> new LedgerEntry(accountId, transferId, null, LedgerDirection.DEBIT));
    }

    @ParameterizedTest
    @ValueSource(strings = {"10.50", "10.500", "0.01"})
    void shouldAcceptValidAmount(String amount) {
        LedgerEntry entry = new LedgerEntry(accountId, transferId, new BigDecimal(amount), LedgerDirection.DEBIT);

        assertThat(entry.getAmount()).isEqualByComparingTo(amount);
    }

    @Test
    void shouldThrowForNullFields() {
        BigDecimal amount = new BigDecimal("10.00");

        assertThrows(NullPointerException.class,
                () -> new LedgerEntry(null, transferId, amount, LedgerDirection.DEBIT));
        assertThrows(NullPointerException.class,
                () -> new LedgerEntry(accountId, null, amount, LedgerDirection.DEBIT));
        assertThrows(NullPointerException.class,
                () -> new LedgerEntry(accountId, transferId, amount, null));
    }
}