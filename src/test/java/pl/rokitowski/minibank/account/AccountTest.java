package pl.rokitowski.minibank.account;

import org.assertj.core.api.Assertions.*;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

class AccountTest {

    @Test
    void rejectsUnknownCurrency(){
        assertThrows(InvalidCurrencyException.class, () -> new Account("XYZ"));
    }

    @Test
    void newAccountWithZeroBalance(){
        Account account = new Account("PLN");

        assertThat(account.getBalance()).isEqualByComparingTo("0");
        assertThat(account.getCurrency()).isEqualTo("PLN");
    }
}