package pl.rokitowski.minibank.account;

import java.math.BigDecimal;

public class InsufficientFundsException extends RuntimeException {
    public InsufficientFundsException(BigDecimal balance, BigDecimal amount) {
        super("Your balance is insufficient: " + balance + " and your amount to withdraw is: " + amount);
    }
}
