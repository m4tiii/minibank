package pl.rokitowski.minibank.user;

public class EmailAlreadyExistsException extends RuntimeException {
    public EmailAlreadyExistsException(String email) {
        super("This email already exists: " + email);
    }
}
