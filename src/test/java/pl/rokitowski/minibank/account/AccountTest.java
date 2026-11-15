package pl.rokitowski.minibank.account;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AccountTest {

    private Account account;

    @BeforeEach
    void setUp() {
        account = new Account("PLN");
    }

    @Test
    void rejectsUnknownCurrency(){
        assertThrows(InvalidCurrencyException.class, () -> new Account("XYZ"));
    }

    @Test
    void newAccountWithZeroBalance(){
        assertThat(account.getBalance()).isEqualByComparingTo("0");
        assertThat(account.getCurrency()).isEqualTo("PLN");
    }

    @Test
    void shouldAddDepositWithValidAmount(){
        BigDecimal deposit = new BigDecimal("100.50");

        account.deposit(deposit);

        assertThat(account.getBalance()).isEqualByComparingTo("100.50");
    }

    @Test
    void shouldThrowDepositWithZeroAmount(){
        BigDecimal deposit = BigDecimal.ZERO;

        assertThrows(InvalidAmountException.class, () -> account.deposit(deposit));
        assertThat(account.getBalance()).isEqualByComparingTo("0");
    }

    @Test
    void shouldThrowDepositWithNegativeAmount(){
        BigDecimal deposit = new BigDecimal("-5");

        assertThrows(InvalidAmountException.class, () -> account.deposit(deposit));
        assertThat(account.getBalance()).isEqualByComparingTo("0");
    }

    @Test
    void shouldThrowDepositWithNullAmount(){
        assertThrows(InvalidAmountException.class, () -> account.deposit(null));
        assertThat(account.getBalance()).isEqualByComparingTo("0");
    }

    @Test
    void shouldThrowDepositWithMoreThanTwoDecimalPlacesAmount(){
        BigDecimal deposit = new BigDecimal("10.555");

        assertThrows(InvalidAmountException.class, () -> account.deposit(deposit));
        assertThat(account.getBalance()).isEqualByComparingTo("0");
    }

    @Test
    void shouldAddDepositWithBorderAmount(){
        BigDecimal deposit = new BigDecimal("100.55");

        account.deposit(deposit);

        assertThat(account.getBalance()).isEqualByComparingTo("100.55");
    }
}