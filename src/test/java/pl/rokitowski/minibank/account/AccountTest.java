package pl.rokitowski.minibank.account;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AccountTest {

    private Account account;

    @BeforeEach
    void setUp() {
        account = new Account("PLN", UUID.randomUUID());
    }

    @Test
    void rejectsUnknownCurrency(){
        assertThrows(InvalidCurrencyException.class, () -> new Account("XYZ", UUID.randomUUID()));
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

    @Test
    void shouldWithdrawWithValidAmount(){
        BigDecimal deposit = new BigDecimal("100.50");
        BigDecimal withdraw = new BigDecimal("10.50");

        account.deposit(deposit);
        account.withdraw(withdraw);

        assertThat(account.getBalance()).isEqualByComparingTo("90.00");
    }

    @Test
    void shouldWithdrawWithBalanceAmount(){
        BigDecimal deposit = new BigDecimal("100.50");
        BigDecimal withdraw = new BigDecimal("100.50");

        account.deposit(deposit);
        account.withdraw(withdraw);

        assertThat(account.getBalance()).isEqualByComparingTo("0.00");
    }

    @Test
    void shouldThrowWithdrawWithInsufficientFundsAmount(){
        BigDecimal deposit = new BigDecimal("100.50");
        BigDecimal withdraw = new BigDecimal("100.51");

        account.deposit(deposit);

        assertThrows(InsufficientFundsException.class, () -> account.withdraw(withdraw));
        assertThat(account.getBalance()).isEqualByComparingTo("100.50");
    }

    @Test
    void shouldThrowWithdrawWithNullAmount(){
        BigDecimal deposit = new BigDecimal("100.50");
        BigDecimal withdraw = null;

        account.deposit(deposit);

        assertThrows(InvalidAmountException.class, () -> account.withdraw(withdraw));
        assertThat(account.getBalance()).isEqualByComparingTo("100.50");
    }
}