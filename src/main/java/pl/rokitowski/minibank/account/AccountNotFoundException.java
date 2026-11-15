package pl.rokitowski.minibank.account;

import java.util.UUID;

public class AccountNotFoundException extends RuntimeException {
    public AccountNotFoundException(UUID id) {
        super("Could not find account with id: " + id);
    }
}
