package pl.rokitowski.minibank.auth;

public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        super("Credentials does not match any existing account");
    }
}
