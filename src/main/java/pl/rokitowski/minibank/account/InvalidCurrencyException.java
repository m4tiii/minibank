package pl.rokitowski.minibank.account;

public class InvalidCurrencyException extends RuntimeException {
    public InvalidCurrencyException(String currency) {
        super("Invalid currency: " + currency);
    }
}
