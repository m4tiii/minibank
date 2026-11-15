package pl.rokitowski.minibank.transfer;

public class DifferentCurrencyException extends RuntimeException {
    public DifferentCurrencyException(String fromCurrency, String toCurrency) {
        super("Currencies don't match: " + fromCurrency + " to " + toCurrency);
    }
}
