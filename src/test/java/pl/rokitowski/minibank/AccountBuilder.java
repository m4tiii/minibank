package pl.rokitowski.minibank;

import pl.rokitowski.minibank.account.Account;

import java.math.BigDecimal;

public class AccountBuilder {

    private String currency = "PLN";
    private BigDecimal balance = BigDecimal.ZERO;

    private AccountBuilder() {
    }

    public static AccountBuilder anAccount() {
        return new AccountBuilder();
    }

    public AccountBuilder withCurrency(String currency) {
        this.currency = currency;
        return this;
    }

    public AccountBuilder withBalance(String balance) {
        this.balance = new BigDecimal(balance);
        return this;
    }

    public Account build() {
        Account account = new Account(currency);
        if (balance.compareTo(BigDecimal.ZERO) > 0) {
            account.deposit(balance);
        }
        return account;
    }
}
