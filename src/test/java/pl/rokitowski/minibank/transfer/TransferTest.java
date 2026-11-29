package pl.rokitowski.minibank.transfer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pl.rokitowski.minibank.account.InvalidAmountException;
import pl.rokitowski.minibank.account.InvalidCurrencyException;

import java.math.BigDecimal;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;



class TransferTest {

    private final UUID from = UUID.randomUUID();
    private final UUID to = UUID.randomUUID();


    @Test
    void shouldCreateTransferWithValidData(){
        Transfer transfer = new Transfer(from, to, new BigDecimal("70.000000"), "PLN", "COMPLETED", UUID.randomUUID());

        assertThat(transfer.getFromAccountId()).isEqualTo(from);
        assertThat(transfer.getToAccountId()).isEqualTo(to);
        assertThat(transfer.getAmount()).isEqualByComparingTo("70.00");
        assertThat(transfer.getCurrency()).isEqualTo("PLN");
        assertThat(transfer.getCreatedAt()).isNotNull();
    }

    @Test
    void shouldThrowWhenSameAccountIsGivenAsDifferentObjects(){
        UUID a = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID b = UUID.fromString("11111111-1111-1111-1111-111111111111");

        assertThrows(SameAccountException.class,
                () -> new Transfer(a,b, new BigDecimal("10"), "PLN", "COMPLETED", UUID.randomUUID()));
    }

    @Test
    void shouldAcceptTransferWhenFromIsSmallerThanTo() {
        UUID smaller = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID bigger = UUID.fromString("ffffffff-ffff-ffff-ffff-ffffffffffff");

        assertThat(new Transfer(smaller, bigger, new BigDecimal("1.00"), "PLN", "COMPLETED", UUID.randomUUID())).isNotNull();
        assertThat(new Transfer(bigger, smaller, new BigDecimal("1.00"), "PLN", "COMPLETED", UUID.randomUUID())).isNotNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-5", "10.001"})
    void shouldThrowForInvalidAmount(String amount) {
        assertThrows(InvalidAmountException.class,
                () -> new Transfer(from, to, new BigDecimal(amount), "PLN", "COMPLETED", UUID.randomUUID()));
    }

    @Test
    void shouldThrowForNullAmount() {
        assertThrows(InvalidAmountException.class,
                () -> new Transfer(from, to, null, "PLN", "COMPLETED", UUID.randomUUID()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"10.50", "10.500", "0.01"})
    void shouldAcceptValidAmount(String amount) {
        Transfer transfer = new Transfer(from, to, new BigDecimal(amount), "PLN", "COMPLETED", UUID.randomUUID());

        assertThat(transfer.getAmount()).isEqualByComparingTo(amount);
    }

    @Test
    void shouldThrowForUnknownCurrency() {
        assertThrows(InvalidCurrencyException.class,
                () -> new Transfer(from, to, new BigDecimal("10.00"), "XYZ", "COMPLETED", UUID.randomUUID()));
    }

    @Test
    void shouldThrowForNullAccountIds() {
        assertThrows(NullPointerException.class,
                () -> new Transfer(null, to, new BigDecimal("10.00"), "PLN", "COMPLETED", UUID.randomUUID()));
        assertThrows(NullPointerException.class,
                () -> new Transfer(from, null, new BigDecimal("10.00"), "PLN", "COMPLETED", UUID.randomUUID()));
    }

}